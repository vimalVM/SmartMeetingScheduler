const functions = require("firebase-functions");
const admin = require("firebase-admin");

admin.initializeApp();
const db = admin.firestore();

/**
 * checkAvailability - Callable Cloud Function
 *
 * Input (data):
 *   - groupId: string
 *   - desiredStart: number (epoch ms)
 *   - durationMs: number (epoch ms, e.g., 3600000 for 1 hour)
 *   - windowEnd: number (epoch ms)
 *
 * Output:
 *   - status: map of memberEmail → "Free" or "Busy"
 *   - busyUntil: map of memberEmail → epoch ms (0 if free)
 *   - suggested: number (epoch ms of suggested start, or -1)
 *   - allFree: boolean
 */
exports.checkAvailability = functions.https.onCall(async (data, context) => {
  // Require authentication
  if (!context.auth) {
    throw new functions.https.HttpsError(
      "unauthenticated",
      "User must be authenticated."
    );
  }

  const { groupId, desiredStart, durationMs, windowEnd } = data;

  if (!groupId || !desiredStart || !durationMs || !windowEnd) {
    throw new functions.https.HttpsError(
      "invalid-argument",
      "Missing required fields: groupId, desiredStart, durationMs, windowEnd"
    );
  }

  // Get group document
  const groupDoc = await db.collection("groups").doc(groupId).get();
  if (!groupDoc.exists) {
    throw new functions.https.HttpsError("not-found", "Group not found.");
  }

  const groupData = groupDoc.data();
  const memberUids = groupData.memberUids || [];
  const memberEmails = groupData.memberEmails || [];
  const desiredEnd = desiredStart + durationMs;

  // Collect busy intervals and per-member status
  const status = {};
  const busyUntil = {};
  const allBusyIntervals = [];
  let allFree = true;

  for (let i = 0; i < memberUids.length; i++) {
    const uid = memberUids[i];
    const email = memberEmails[i] || uid;

    // Query this member's calendar events that overlap the desired window
    const eventsSnap = await db
      .collection("events")
      .doc(uid)
      .collection("calendarEvents")
      .where("startTime", "<", desiredEnd)
      .where("endTime", ">", desiredStart)
      .get();

    let isBusy = false;
    let maxBusyEnd = 0;

    eventsSnap.forEach((doc) => {
      const event = doc.data();
      allBusyIntervals.push({
        start: event.startTime,
        end: event.endTime,
      });

      // Check overlap with desired time
      if (event.startTime < desiredEnd && event.endTime > desiredStart) {
        isBusy = true;
        maxBusyEnd = Math.max(maxBusyEnd, event.endTime);
      }
    });

    if (isBusy) {
      allFree = false;
      status[email] = "Busy";
      busyUntil[email] = maxBusyEnd;
    } else {
      status[email] = "Free";
      busyUntil[email] = 0;
    }
  }

  // If all free, suggest the desired time
  if (allFree) {
    return {
      status,
      busyUntil,
      suggested: desiredStart,
      allFree: true,
    };
  }

  // Find earliest free slot using interval merge
  const suggested = findEarliestFreeSlot(
    allBusyIntervals,
    desiredStart,
    durationMs,
    windowEnd
  );

  return {
    status,
    busyUntil,
    suggested,
    allFree: false,
  };
});

/**
 * Interval merge algorithm to find the earliest free slot.
 */
function findEarliestFreeSlot(busyIntervals, desiredStart, durationMs, windowEnd) {
  if (busyIntervals.length === 0) {
    return desiredStart;
  }

  // Sort by start time
  busyIntervals.sort((a, b) => a.start - b.start);

  // Merge overlapping intervals
  const merged = [{ ...busyIntervals[0] }];
  for (let i = 1; i < busyIntervals.length; i++) {
    const current = merged[merged.length - 1];
    const next = busyIntervals[i];

    if (next.start <= current.end) {
      current.end = Math.max(current.end, next.end);
    } else {
      merged.push({ ...next });
    }
  }

  // Scan for first gap
  let probe = desiredStart;
  for (const slot of merged) {
    if (probe + durationMs <= slot.start) {
      return probe;
    }
    probe = Math.max(probe, slot.end);
  }

  // After all slots
  if (probe + durationMs <= windowEnd) {
    return probe;
  }

  return -1;
}

/**
 * onMeetingCreated - Firestore trigger
 *
 * When a new meeting document is created in /meetings/{meetingId},
 * sends FCM push notifications to all group members.
 */
exports.onMeetingCreated = functions.firestore
  .document("meetings/{meetingId}")
  .onCreate(async (snap, context) => {
    const meetingData = snap.data();
    const { groupId, meetLink, title } = meetingData;

    if (!groupId) {
      console.log("No groupId in meeting document, skipping.");
      return null;
    }

    // Get the group to find member UIDs
    const groupDoc = await db.collection("groups").doc(groupId).get();
    if (!groupDoc.exists) {
      console.log("Group not found:", groupId);
      return null;
    }

    const groupData = groupDoc.data();
    const memberUids = groupData.memberUids || [];

    // Collect FCM tokens for all members
    const tokens = [];
    for (const uid of memberUids) {
      const userDoc = await db.collection("users").doc(uid).get();
      if (userDoc.exists) {
        const userData = userDoc.data();
        if (userData.fcmToken) {
          tokens.push(userData.fcmToken);
        }
      }
    }

    if (tokens.length === 0) {
      console.log("No FCM tokens found for group members.");
      return null;
    }

    // Build FCM message
    const message = {
      tokens: tokens,
      data: {
        type: "meeting_invite",
        meetLink: meetLink || "",
        title: title || "New Meeting",
        meetingId: context.params.meetingId,
      },
      notification: {
        title: "📅 New Meeting: " + (title || "Meeting"),
        body: meetLink
          ? "Join the meeting: " + meetLink
          : "You have been invited to a new meeting.",
      },
      android: {
        priority: "high",
        notification: {
          channelId: "meeting_notifications",
        },
      },
    };

    try {
      const response = await admin.messaging().sendEachForMulticast(message);
      console.log(
        `Successfully sent ${response.successCount}/${tokens.length} notifications.`
      );

      if (response.failureCount > 0) {
        response.responses.forEach((resp, idx) => {
          if (!resp.success) {
            console.error(`Failed to send to token ${idx}:`, resp.error);
          }
        });
      }
    } catch (error) {
      console.error("Error sending FCM notifications:", error);
    }

    return null;
  });
