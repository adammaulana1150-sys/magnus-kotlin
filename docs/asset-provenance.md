# Chess piece artwork provenance

## Source and author

The twelve Cburnett SVGs are the source for the board piece artwork. Each
Wikimedia Commons file page identifies the source as Cburnett's own work, dated
27 December 2006:

| Source SVG | Android VectorDrawable |
| --- | --- |
| [Chess_klt45.svg](https://commons.wikimedia.org/wiki/File:Chess_klt45.svg) | `piece_white_king.xml` |
| [Chess_kdt45.svg](https://commons.wikimedia.org/wiki/File:Chess_kdt45.svg) | `piece_black_king.xml` |
| [Chess_qlt45.svg](https://commons.wikimedia.org/wiki/File:Chess_qlt45.svg) | `piece_white_queen.xml` |
| [Chess_qdt45.svg](https://commons.wikimedia.org/wiki/File:Chess_qdt45.svg) | `piece_black_queen.xml` |
| [Chess_rlt45.svg](https://commons.wikimedia.org/wiki/File:Chess_rlt45.svg) | `piece_white_rook.xml` |
| [Chess_rdt45.svg](https://commons.wikimedia.org/wiki/File:Chess_rdt45.svg) | `piece_black_rook.xml` |
| [Chess_blt45.svg](https://commons.wikimedia.org/wiki/File:Chess_blt45.svg) | `piece_white_bishop.xml` |
| [Chess_bdt45.svg](https://commons.wikimedia.org/wiki/File:Chess_bdt45.svg) | `piece_black_bishop.xml` |
| [Chess_nlt45.svg](https://commons.wikimedia.org/wiki/File:Chess_nlt45.svg) | `piece_white_knight.xml` |
| [Chess_ndt45.svg](https://commons.wikimedia.org/wiki/File:Chess_ndt45.svg) | `piece_black_knight.xml` |
| [Chess_plt45.svg](https://commons.wikimedia.org/wiki/File:Chess_plt45.svg) | `piece_white_pawn.xml` |
| [Chess_pdt45.svg](https://commons.wikimedia.org/wiki/File:Chess_pdt45.svg) | `piece_black_pawn.xml` |

Unmodified source SVGs are kept in `docs/assets/cburnett-originals/`.

## Selected licence

The Commons pages offer multiple licences. The BSD 3-Clause option was selected
for all twelve files. Its page text uses the placeholder “The author”; below it
is resolved to the named author, Cburnett.

Copyright © Cburnett

Redistribution and use in source and binary forms, with or without modification,
are permitted provided that the following conditions are met:

1. Redistributions of source code must retain the above copyright notice, this
   list of conditions and the following disclaimer.
2. Redistributions in binary form must reproduce the above copyright notice,
   this list of conditions and the following disclaimer in the documentation
   and/or other materials provided with the distribution.
3. Neither the name of Cburnett nor the names of its contributors may be used
   to endorse or promote products derived from this software without specific
   prior written permission.

THIS SOFTWARE IS PROVIDED BY Cburnett AND CONTRIBUTORS "AS IS" AND ANY EXPRESS
OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF
MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO
EVENT SHALL Cburnett AND CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT,
INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT
LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF
LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE
OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF
ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.

## Conversion changes and comparison

Each 45 × 45 SVG was converted to a 45dp Android VectorDrawable with a 45 × 45
viewport. Geometry, fill/stroke colors, stroke widths, line caps and joins, and
group transforms were retained. SVG `<circle>` elements were represented by
equivalent vector arc paths. The two knight-eye matrix transforms were
represented by VectorDrawable scale/rotation/translation groups. SVG metadata,
DTD declarations, and presentation-style inheritance were converted or omitted
as Android resource syntax requires; no piece artwork was redrawn or recolored.

All twelve conversions were checked against their original XML: path data and
circle geometry were matched in source order, geometry counts were checked, and
every SVG transform was represented in the corresponding vector. The Android
resource compiler and on-device board tests also validate that the converted
drawables load and render.
