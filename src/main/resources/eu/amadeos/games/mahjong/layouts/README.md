# Layout files

One file per layout. `layer Z [DC DR]` starts layer Z (0 is the table); every following line is one row of
full tiles, `#` a tile and `.` none. DC and DR shift the whole layer right and down by half a tile, so a
layer can sit between the tiles below it. Every tile above the table must lie fully on tiles of the layer
below. The tile count must be even; 144 uses the whole set. `level` is easy, medium, hard, classic or quick.
