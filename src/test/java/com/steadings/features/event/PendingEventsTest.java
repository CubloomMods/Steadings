package com.steadings.features.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.steadings.features.instance.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PendingEventsTest {
    private final PendingEvents pending = new PendingEvents();
    private final List<String> committed = new ArrayList<>();

    private LandmarkEvent add(LandmarkEvent.Kind kind, String dimension) {
        LandmarkEvent event =
                new LandmarkEvent(
                        kind,
                        dimension,
                        "steadings:camp",
                        0,
                        Optional.empty(),
                        Optional.empty(),
                        false);
        pending.add(event);
        return event;
    }

    private LandmarkEvent add(LandmarkEvent.Kind kind, UUID resident) {
        LandmarkEvent event =
                new LandmarkEvent(
                        kind,
                        "a",
                        "steadings:camp",
                        0,
                        Optional.of(
                                new LandmarkEvent.ResidentRef(
                                        "guard", new Point(0, 64, 0), resident)),
                        Optional.empty(),
                        false);
        pending.add(event);
        return event;
    }

    private List<LandmarkEvent> take() {
        return pending.take(dimension -> committed.add(dimension));
    }

    @Test
    void eventsLeaveOnceInTheOrderTheyHappened() {
        LandmarkEvent first = add(LandmarkEvent.Kind.ATTACKED, "a");
        LandmarkEvent second = add(LandmarkEvent.Kind.DESTROYED, "a");

        assertEquals(List.of(first, second), take());
        assertEquals(List.of(), take());
    }

    @Test
    void aDimensionIsSavedOnceAndOnlyForLastingChanges() {
        add(LandmarkEvent.Kind.ATTACKED, "a");
        add(LandmarkEvent.Kind.DIED, "b");
        add(LandmarkEvent.Kind.DESTROYED, "b");

        take();

        assertEquals(List.of("b"), committed);
    }

    @Test
    void anAttackAloneSavesNothing() {
        add(LandmarkEvent.Kind.ATTACKED, "a");

        take();

        assertEquals(List.of(), committed);
    }

    @Test
    void aFailedSaveDropsOnlyThatDimensionsLastingChangesForGood() {
        LandmarkEvent hit = add(LandmarkEvent.Kind.ATTACKED, "a");
        add(LandmarkEvent.Kind.DESTROYED, "a");
        LandmarkEvent elsewhere = add(LandmarkEvent.Kind.DESTROYED, "b");

        List<LandmarkEvent> delivered = pending.take(dimension -> !dimension.equals("a"));

        assertEquals(List.of(hit, elsewhere), delivered);
        assertEquals(List.of(), take());
    }

    @Test
    void whatHappensDuringDeliveryWaitsForTheNextTime() {
        LandmarkEvent first = add(LandmarkEvent.Kind.DESTROYED, "a");

        List<LandmarkEvent> delivered = take();
        LandmarkEvent later = add(LandmarkEvent.Kind.DIED, "a");

        assertEquals(List.of(first), delivered);
        assertEquals(List.of(later), take());
    }

    @Test
    void onlyTheDeathOfTheOneWhoLivesOnIsTakenBack() {
        UUID converted = UUID.randomUUID();
        LandmarkEvent hit = add(LandmarkEvent.Kind.ATTACKED, converted);
        add(LandmarkEvent.Kind.DIED, converted);
        LandmarkEvent other = add(LandmarkEvent.Kind.DIED, UUID.randomUUID());
        LandmarkEvent destroyed = add(LandmarkEvent.Kind.DESTROYED, "a");

        pending.withdrawDeath(converted);

        assertEquals(List.of(hit, other, destroyed), take());
    }

    @Test
    void stoppingDropsWhatWasNotDelivered() {
        add(LandmarkEvent.Kind.DIED, "a");
        add(LandmarkEvent.Kind.ATTACKED, "a");

        assertEquals(2, pending.discard());
        assertEquals(List.of(), take());
        assertEquals(0, pending.discard());
    }

    @Test
    void whatReactionsSetOffIsAnsweredOnlyOnce() {
        add(LandmarkEvent.Kind.ATTACKED, "a");
        List<Integer> handled = new ArrayList<>();

        for (int round = 0; round < 5; round++) {
            pending.deliver(
                    take(),
                    event -> {
                        handled.add(event.depth());
                        add(LandmarkEvent.Kind.ATTACKED, "a");
                    },
                    (event, failed) -> {});
        }

        assertEquals(List.of(0, 1), handled);
    }

    @Test
    void aDestructionIsAlwaysHandedOverAndAFailureStopsNothing() {
        add(LandmarkEvent.Kind.ATTACKED, "a");
        add(LandmarkEvent.Kind.ATTACKED, "a");
        List<LandmarkEvent.Kind> handled = new ArrayList<>();
        pending.deliver(
                take(),
                event -> {
                    add(LandmarkEvent.Kind.ATTACKED, "a");
                    throw new IllegalStateException();
                },
                (event, failed) -> handled.add(event.kind()));
        assertEquals(2, handled.size());
        assertEquals(List.of(1, 1), take().stream().map(LandmarkEvent::depth).toList());

        add(LandmarkEvent.Kind.ATTACKED, "a");
        pending.deliver(
                take(),
                event -> pending.deliver(List.of(), next -> {}, (next, failed) -> {}),
                (event, failed) -> {});
        add(LandmarkEvent.Kind.DIED, "a");
        assertEquals(List.of(0), take().stream().map(LandmarkEvent::depth).toList());

        LandmarkEvent deep =
                new LandmarkEvent(
                        LandmarkEvent.Kind.DESTROYED,
                        "a",
                        "steadings:camp",
                        0,
                        Optional.empty(),
                        Optional.empty(),
                        false,
                        3);
        pending.deliver(List.of(deep), event -> handled.add(event.kind()), (event, failed) -> {});
        assertEquals(LandmarkEvent.Kind.DESTROYED, handled.get(2));
    }
}
