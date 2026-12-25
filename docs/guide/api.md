# For mod developers

How another mod asks Steadings about landmarks.

## For mod developers
`com.steadings.api.Landmarks` answers on the server thread, from saved state, without loading chunks:

```java
import com.steadings.api.PublicEnums.LandmarkStatus;

Optional<LandmarkInfo> nearest = Landmarks.findNearest(level, ResourceLocation.parse("steadings:watchtower"), pos, 2000);
LandmarkStatus status = Landmarks.status(server, nearest.orElseThrow().ref());   // ACTIVE, DESTROYED or UNKNOWN
```

A landmark is known once the chunk it starts in has been loaded. To search unexplored land, use Minecraft's structure search (`ChunkGenerator.findNearestMapStructure`), build a `LandmarkRef` from the dimension, the type and the chunk of the result, and skip it if its status is `DESTROYED`. `UNKNOWN` does not mean destroyed.
