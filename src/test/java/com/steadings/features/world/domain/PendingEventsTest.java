package com.steadings.features.world.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.steadings.core.constants.Enums.LandmarkEventKind;
import com.steadings.features.event.LandmarkEvent;
import com.steadings.shared.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PendingEventsTest {
    private final PendingEvents pending = new PendingEvents();
    private final List<String> committed = new ArrayList<>();

    private LandmarkEvent add(LandmarkEventKind kind, String dimension) {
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

    private LandmarkEvent add(LandmarkEventKind kind, UUID resident) {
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
        return pending.take(event -> true, dimension -> committed.add(dimension));
    }

    @Nested
    @DisplayName("Method take() behaves correctly")
    class TakeMethod {
        @Test
        void takeReturnsEventsOnceInTheOrderTheyHappened() {
            LandmarkEvent first = add(LandmarkEventKind.ATTACKED, "a");
            LandmarkEvent second = add(LandmarkEventKind.DESTROYED, "a");

            assertEquals(List.of(first, second), take());
            assertEquals(List.of(), take());
        }

        @Test
        void takeSavesADimensionOnceAndOnlyForLastingChanges() {
            add(LandmarkEventKind.ATTACKED, "a");
            add(LandmarkEventKind.DIED, "b");
            add(LandmarkEventKind.DESTROYED, "b");

            take();

            assertEquals(List.of("b"), committed);
        }

        @Test
        void takeSavesNothingForAnAttackAlone() {
            add(LandmarkEventKind.ATTACKED, "a");

            take();

            assertEquals(List.of(), committed);
        }

        @Test
        void takeDropsOnlyThatDimensionsLastingChangesAfterAFailedSave() {
            LandmarkEvent hit = add(LandmarkEventKind.ATTACKED, "a");
            add(LandmarkEventKind.DESTROYED, "a");
            LandmarkEvent elsewhere = add(LandmarkEventKind.DESTROYED, "b");

            List<LandmarkEvent> delivered =
                    pending.take(event -> true, dimension -> !dimension.equals("a"));

            assertEquals(List.of(hit, elsewhere), delivered);
            assertEquals(List.of(), take());
        }

        @Test
        void takeSavesNothingForALastingChangeNothingActsOn() {
            LandmarkEvent died = add(LandmarkEventKind.DIED, "a");

            List<LandmarkEvent> delivered =
                    pending.take(event -> false, dimension -> committed.add(dimension));

            assertEquals(List.of(died), delivered);
            assertEquals(List.of(), committed);
        }

        @Test
        void takeLeavesWhatHappensDuringDeliveryForTheNextTime() {
            LandmarkEvent first = add(LandmarkEventKind.DESTROYED, "a");

            List<LandmarkEvent> delivered = take();
            LandmarkEvent later = add(LandmarkEventKind.DIED, "a");

            assertEquals(List.of(first), delivered);
            assertEquals(List.of(later), take());
        }
    }

    @Nested
    @DisplayName("Method withdrawDeath() behaves correctly")
    class WithdrawDeathMethod {
        @Test
        void withdrawDeathTakesBackOnlyTheDeathOfTheOneWhoLivesOn() {
            UUID converted = UUID.randomUUID();
            LandmarkEvent hit = add(LandmarkEventKind.ATTACKED, converted);
            add(LandmarkEventKind.DIED, converted);
            LandmarkEvent other = add(LandmarkEventKind.DIED, UUID.randomUUID());
            LandmarkEvent destroyed = add(LandmarkEventKind.DESTROYED, "a");

            pending.withdrawDeath(converted);

            assertEquals(List.of(hit, other, destroyed), take());
        }
    }

    @Nested
    @DisplayName("Method discard() behaves correctly")
    class DiscardMethod {
        @Test
        void discardDropsWhatWasNotDelivered() {
            add(LandmarkEventKind.DIED, "a");
            add(LandmarkEventKind.ATTACKED, "a");

            assertEquals(2, pending.discard());
            assertEquals(List.of(), take());
            assertEquals(0, pending.discard());
        }
    }

    @Nested
    @DisplayName("Method deliver() behaves correctly")
    class DeliverMethod {
        @Test
        void deliverAnswersWhatReactionsSetOffOnlyOnce() {
            add(LandmarkEventKind.ATTACKED, "a");
            List<Integer> handled = new ArrayList<>();

            for (int round = 0; round < 5; round++) {
                pending.deliver(
                        take(),
                        event -> {
                            handled.add(event.depth());
                            add(LandmarkEventKind.ATTACKED, "a");
                        },
                        (event, failed) -> {});
            }

            assertEquals(List.of(0, 1), handled);
        }

        @Test
        void deliverAlwaysHandsOverADestructionAndGoesOnAfterAFailure() {
            add(LandmarkEventKind.ATTACKED, "a");
            add(LandmarkEventKind.ATTACKED, "a");
            List<LandmarkEventKind> handled = new ArrayList<>();
            pending.deliver(
                    take(),
                    event -> {
                        add(LandmarkEventKind.ATTACKED, "a");
                        throw new IllegalStateException();
                    },
                    (event, failed) -> handled.add(event.kind()));
            assertEquals(2, handled.size());
            assertEquals(List.of(1, 1), take().stream().map(LandmarkEvent::depth).toList());

            add(LandmarkEventKind.ATTACKED, "a");
            pending.deliver(
                    take(),
                    event -> pending.deliver(List.of(), next -> {}, (next, failed) -> {}),
                    (event, failed) -> {});
            add(LandmarkEventKind.DIED, "a");
            assertEquals(List.of(0), take().stream().map(LandmarkEvent::depth).toList());

            LandmarkEvent deep =
                    new LandmarkEvent(
                            LandmarkEventKind.DESTROYED,
                            "a",
                            "steadings:camp",
                            0,
                            Optional.empty(),
                            Optional.empty(),
                            false,
                            3);
            pending.deliver(
                    List.of(deep), event -> handled.add(event.kind()), (event, failed) -> {});
            assertEquals(LandmarkEventKind.DESTROYED, handled.get(2));
        }
    }
}
