# Raid Den world-generation rate — 2026-10-31

The integrated r14 profile has `dimension_spawn_rate["minecraft:overworld"] = 2048`.
`FabricFeatures` adds one placed-feature attempt per generated chunk in every
biome tagged `minecraft:is_overworld`; the placement chooses one X/Z in that
chunk, moves to the surface heightmap, then the feature rolls `1 in X`.
The previous configuration allowed one successful roll per 2048 feature
attempts. The rate is stochastic, not a hard distance guarantee, so nearby dens
can still occur by chance.

Raid crystals are intentionally surface-accessible and currently have no
progression gate. The dens are part of the overworld biome tag broadly, rather
than being limited to a short list of rare biomes. That behavior is retained;
the configured density is the problem for this large modpack.

The new default and integrated r15 profile use **1 in 8192 eligible generated
chunks**, four times rarer than r14 and 32 times rarer than the original 1 in
256 setting. This is still a random per-chunk roll, so neighboring dens remain
possible; the change reduces expected density rather than enforcing a minimum
distance. Existing chunks and dens are unchanged. Changing
`dimension_spawn_rate` affects only chunks generated after the new value is
active.

The currently open r14 profile's existing
`config/cobblemonraiddens/common.json5` explicitly contains `2048`; a JAR default
change will not replace that user setting. The new integrated r15 ZIP therefore
ships an explicit `8192` value, and the updated JAR default is also `8192`. The
user's open game was not modified. New density applies only to newly generated
chunks in the imported r15 profile.
