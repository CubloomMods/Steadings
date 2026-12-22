package com.steadings.resident;

import com.google.gson.JsonObject;

/** Who stands in a slot: an entity id (any mod) and optional extra entity data (NBT as JSON). */
public record Resident(String entity, JsonObject nbt) {}
