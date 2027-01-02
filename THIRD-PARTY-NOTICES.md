# Third-Party Notices

Rollingcats Transit Expansion (RTE) is licensed under GPL-3.0-or-later (see LICENSE.txt).
It incorporates the following third-party software, which remains under its own license.
The notices below are reproduced as required by the respective licenses.

---

## Nemo's Transit Expansion (mtr-nte)

Portions of the rendering layer under `cn.jstxjf_.rte.gfx` and `cn.jstxjf_.rte.gfxext`
are derived from the `sowcer` and `sowcerext` packages of Nemo's Transit Expansion
(https://github.com/zbx1425/mtr-nte), used and modified under the MIT License.

**Code only.** No NTE models, textures or sounds are bundled with RTE. The D51 and
DK3 assets previously present were removed on 2026-08-18 — see `ASSET_AUDIT.md`.
NTE targets MTR 3.x and cannot be installed alongside MTR 4, so those vehicles are
simply not available in RTE.

```
MIT License

Copyright (c) 2022-present Zbx1425

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

---

## Minecraft Mappings

Minecraft 1.21.1 builds bundle a modified copy of the holder, mapper, registry
and render classes under `cn.jstxjf_.rte.mapping`, adapted from the 1.20.4
mappings. Licensed under the MIT License.
Copyright (c) 2023 Jonathan Ho.
Source: https://github.com/Minecraft-Transit-Railway/Minecraft-Mappings

## Obj (de.javagl.obj)

A modified copy of version 0.3.0 lives in `cn.jstxjf_.rte.gfxext.obj`. The changes, first made
in Nemo's Transit Expansion, read `o` object groups, trim each line, default material colours
to white and keep material names when splitting by group. Licensed under the MIT License.
Copyright (c) 2008-2015 Marco Hutter.
Source: https://github.com/javagl/Obj

## Mozilla Rhino

Included as a nested jar (jar-in-jar). Licensed under the
Mozilla Public License 2.0 (https://www.mozilla.org/MPL/2.0/).
Source: https://github.com/mozilla/rhino

## GraalVM JavaScript

GraalJS, Truffle, the Graal SDK and TRegex are included as nested jars (jar-in-jar).
Licensed under the Universal Permissive License v1.0.
Source: https://github.com/oracle/graaljs

## ICU4J

Forge and NeoForge include ICU4J as a nested jar for GraalJS and TRegex.
The Unicode license and third-party notices are in the nested jar's LICENSE file.
Source: https://github.com/unicode-org/icu

## imgui-java

Included as a nested jar (jar-in-jar). Licensed under the MIT License.
Copyright (c) 2020 Aleksandr Popov.
Source: https://github.com/SpaiR/imgui-java

`rte/natives/android-arm64/libimgui-java64.so` and
`rte/natives/android-x86_64/libimgui-java64.so` are built by
`scripts/build_imgui_android.py` from imgui-java 1.86.12 and the sources it
pins, all licensed under the MIT License: Dear ImGui (docking branch,
Copyright (c) 2014-2021 Omar Cornut), imgui_club (Copyright (c) 2017-2019
Omar Cornut), ImPlot (Copyright (c) 2020 Evan Pezent), imnodes (Copyright (c)
2019 Johann Muszynski), ImGuizmo (Copyright (c) 2016 Cedric Guillemet),
imgui-node-editor (Copyright (c) 2019 Michał Cichoń), ImGuiColorTextEdit
(Copyright (c) 2017 BalazsJako), ImGuiFileDialog (Copyright (c) 2018-2020
Stephane Cuillerdier) and imgui-knobs (Copyright (c) 2022 Simon Altschuler).

## JPinyin

Included as a nested jar (jar-in-jar). Licensed under the GNU General Public License v3.0.
Source: https://github.com/stuxuhai/jpinyin

## MessagePack for Java (msgpack-core)

Included as a nested jar (jar-in-jar). Licensed under the Apache License 2.0 (https://www.apache.org/licenses/LICENSE-2.0).
Source: https://github.com/msgpack/msgpack-java

## JOML

Included as a nested jar (jar-in-jar) in Minecraft 1.19.2 builds only.
Licensed under the MIT License. Copyright (c) 2015-2024 JOML.
Source: https://github.com/JOML-CI/JOML

## three.js

Bundled as `assets/rte/web/vendor/three/` (`three.module.min.js` and
`OrbitControls.js` from three 0.160.0) for the 3D view of the online map.
Licensed under the MIT License; the full text is in `assets/rte/web/vendor/three/LICENSE.txt`.
Copyright (c) 2010-2023 three.js authors.
Source: https://github.com/mrdoob/three.js

## Noto Sans CJK TC

Bundled as `assets/mtr/font/noto-sans-cjk-tc-medium.otf` (15.8 MB) for in-game
CJK text rendering. Licensed under the SIL Open Font License, Version 1.1.
Copyright 2014-2021 Adobe (https://adobe.com/), with Reserved Font Name 'Source'.
Source: https://github.com/notofonts/noto-cjk
License: https://scripts.sil.org/OFL

The SIL OFL requires that this notice accompany the font in any distribution.
The font is bundled unmodified and is not sold separately.
