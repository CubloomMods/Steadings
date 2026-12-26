package com.steadings.features.anchor.domain.calculators;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BlockChangeCalculatorTest {

    @Nested
    @DisplayName("Method allows() behaves correctly")
    class AllowsMethod {
        @ParameterizedTest
        @CsvSource({
            "grass_block,dirt",
            "dirt,grass_block",
            "grass_block,dirt_path",
            "crimson_nylium,netherrack",
            "copper_block,exposed_copper",
            "exposed_copper,waxed_exposed_copper",
            "cut_copper,oxidized_cut_copper",
            "red_concrete_powder,red_concrete",
            "oak_log,stripped_oak_log",
            "sponge,wet_sponge",
            "wet_sponge,sponge"
        })
        void allowsWhatTheGameMakesOfTheBlock(String from, String to) {
            assertTrue(BlockChangeCalculator.allows("minecraft:" + from, "minecraft:" + to));
        }

        @ParameterizedTest
        @CsvSource({
            "magma_block,air",
            "sand,air",
            "grass_block,stone",
            "stone,dirt",
            "dirt,netherrack",
            "copper_block,cut_copper",
            "copper_ore,copper_block",
            "red_concrete,red_concrete_powder",
            "red_concrete_powder,blue_concrete",
            "stripped_oak_log,oak_log",
            "poppy,air",
            "ice,water"
        })
        void allowsNothingElseInItsPlace(String from, String to) {
            assertFalse(BlockChangeCalculator.allows("minecraft:" + from, "minecraft:" + to));
        }
    }
}
