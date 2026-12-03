# Meeting Room Scheduler - Design

## System Architecture
The system consists of a `MeetingRoomScheduler` that orchestrates bookings, users, and rooms. It delegates room selection to an injected `RoomAllocationStrategy`. `Meeting`s trigger events that notify `NotificationListener`s.

### Booking flow
1. `book_meeting` asks the allocation strategy for a room. Best fit keeps the rooms whose capacity is at least the request, that have every requested amenity and that show no overlap, then picks the one with the smallest capacity (Python `allocation_strategy.py`, Java `BestFitAllocationStrategy.java`).
2. The scheduler assigns an id of the form `M1`, `M2` and so on.
3. The chosen room books the meeting under its own lock, and re-checks for overlap. If another thread took the slot between steps 1 and 3, the booking returns no meeting (`None` in Python, `null` in Java v1).
4. On success the scheduler adds the meeting to each attendee's history and then calls each listener's `on_meeting_booked`.

### Interval rule
An `Interval` is half open: `[start, end)`. Two intervals overlap when each starts before the other ends. A meeting ending at 10 and one starting at 10 do not overlap. The constructor rejects `start >= end` (Python `interval.py`).

### What each version stores per room
- v1 keeps a list of meetings per room and scans it for overlap, in Python and in Java.
- v2 differs by language. Python v2 `meeting_room.py` keeps an `IntervalTree`. Java v2 `MeetingRoom.java` still checks overlap in a loop, although an `IntervalTree.java` file exists in that folder.
- v3 keeps an interval tree per room in both languages. Python v3 and Java v3 add `cancel_meeting`, `reschedule_meeting` and recurring bookings for `daily` and `weekly`, where a step is 86,400 or 7 times 86,400 time units (seconds, if timestamps are seconds). The allocation strategy in Python v3 `_is_available` still scans the meeting list of each room, so the tree speeds the final booking check but not that scan.

### Common free slots
`find_common_free_slots` collects the busy intervals of all given users, sorts them, merges the ones that touch or overlap, and returns the gaps inside the search window. It exists in v1, v2 and v3 for both languages. With no busy intervals it returns the whole window.

### Failure handling
- v3 `reschedule_meeting` cancels the old meeting first and then books a new one. If the new booking fails, the old one is already gone and the method returns no meeting. The rebuild also passes an empty amenity list and uses the attendee count as the capacity (Python and Java v3).
- v1 and v2 have no cancel or reschedule. PROBLEM.md's roadmap lists them under v2, which is a difference between the text and the code.

## Class Diagram

```mermaid
classDiagram
    class User {
        +String id
        +String name
        +String email
    }
    class MeetingRoom {
        +String id
        +int capacity
        +List~String~ amenities
        +List~Meeting~ getBookedMeetings()
        +boolean bookMeeting(Meeting meeting)
    }
    class Meeting {
        +String id
        +String title
        +Interval interval
        +List~User~ attendees
        +MeetingRoom room
    }
    class Interval {
        +long startTime
        +long endTime
        +boolean overlaps(Interval other)
    }
    class RoomAllocationStrategy {
        <<interface>>
        +MeetingRoom allocateRoom(List~MeetingRoom~ rooms, int capacity, Interval interval, List~String~ amenities)
    }
    class BestFitAllocationStrategy {
        +MeetingRoom allocateRoom(...)
    }
    class NotificationListener {
        <<interface>>
        +void onMeetingBooked(Meeting meeting)
        +void onMeetingCancelled(Meeting meeting)
    }
    class MeetingRoomScheduler {
        -List~MeetingRoom~ rooms
        -RoomAllocationStrategy allocationStrategy
        -List~NotificationListener~ notificationListeners
        +Meeting bookMeeting(...)
        +void cancelMeeting(...)
        +List~Interval~ findCommonFreeSlots(...)
    }
    
    MeetingRoomScheduler --> RoomAllocationStrategy
    MeetingRoomScheduler o-- MeetingRoom
    MeetingRoomScheduler o-- NotificationListener
    MeetingRoom o-- Meeting
    Meeting --> Interval
    Meeting o-- User
```

## Sequence Diagram

```mermaid
sequenceDiagram
    actor User
    participant Scheduler as MeetingRoomScheduler
    participant Strategy as BestFitAllocationStrategy
    participant Room as MeetingRoom
    participant Notifier as NotificationListener
    
    User->>Scheduler: bookMeeting(capacity, interval, amenities, attendees)
    Scheduler->>Strategy: allocateRoom(rooms, capacity, interval, amenities)
    Strategy-->>Scheduler: selectedRoom
    Scheduler->>Room: bookMeeting(meeting)
    Room-->>Scheduler: success
    Scheduler->>Notifier: onMeetingBooked(meeting)
    Scheduler-->>User: meeting Details
```
