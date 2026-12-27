[???]
- added optional support for the new Entity Data Features (EDF) server mod: with EDF on the server and client, properties that don't update use the spawn conditions the server recorded, so every player sees the same variants
- added the `spawnReason` property (requires EDF on the server), e.g. `spawnReason.1=spawner breeding`
- the `name` property can now match block entity custom names when the server has EDF, without requireing you to interact with them first
- added a "Server Sync" category to the config screen when EDF is installed
- fixed the `blockAbove` and `blockAboveSolid` properties never being read (they read `blockBelow` / `blockBelowSolid` instead)
- fixed a "Not building!" crash when rendering emissive armor trims in 1.21 & 1.21.1 (#529)
- fixed emissive textures being hidden behind the model for shulkers, shulker boxes, and mob skulls
- the `nbt` property `range:` test now supports decimal ranges e.g. `nbt.1.ScaleFactor=range:0.5-1.5`, whole number ranges are unchanged (#324)
- fixed the player skin feature coat not following the body pose in 1.21.2 - 1.21.8, e.g. while sneaking
- fixed player skin feature noses & coats still rendering when the head, body, or jacket they attach to is hidden
- the `entityRenderLayerOverride` property now only applies to the texture its properties file is for (and its variants), instead of every texture of that entity, e.g. `creeper.properties` no longer breaks the charged creeper armor (#376). To affect other layers, e.g. sheep wool, add the property to their own properties file
- fixed random textures not applying to guardian beams, dragon fireballs, end crystal beams, and the exploding dragon texture (#367)
- fixed the dying ender dragon losing its random texture in 26.1+
- `wither_invulnerable.png` can now fallback to using `wither.properties` if it doesnt have its own properties file (#367)

[7.2.11]
- the config screen search bar is now case insensitive
- eye textures can now fallback to using the base textures properties if they dont have one themselves
- fixed random & emissive textures not working for some block entities

[7.2.10]
- fixed random textures not applying to enchanted armor & elytras in 26.3+ (#517)
- fixed random textures not applying to enchanted tridents & shields in 26.3+
- fixed random textures not applying to translucent entities (e.g. invisible entities seen in spectator) in 26.3
- fixed emissive armor trim textures not rendering, e.g. `textures/trims/entity/humanoid/coast_gold_e.png`
- fixed emissive armor trim textures not rendering on leggings, or for trim materials containing an underscore e.g. `gold_darker`
- fixed emissive armor & trim textures being hidden behind the armor layer they overlay
- added emissive armor trim support for 26.3+, using the same texture paths as previous versions
- fixed some issues with normal emissive armor

[7.2.9]
- added 26.4 support
- improved the `blocks` property consistency while an entity is jumping or stepping down a block (used to read 'air' momentarily)

[7.2.8]
- readded original Forge support for 26.x
- fixed a skin feature tool crash
- fixed crash with older skin shuffle versions e.g. 1.21.1 (just the crash, some functionality of skin shuffle might be broken)
- fixed a memory leak with amendments skull piles
- fixed the skin transparency settings breaking old 64x32 "Notch" format skin transparency
- improved player skin feature loading
- fixed nbt property list indexes e.g. `nbt.1.HandItems.0.id` not reading into the indexed element, or not working as the final instruction
- fixed nbt property read failures being retried and logged every frame
- fixed random & emissive paintings in 1.21.9+
- fixed non-english text in .properties files 
- fixed the `name` property breaking with color formatting
- fixed the `biomes` property not matching datapack biomes with nested ids e.g. `mypack:forest/redwood`
- fixed player skin features sometimes using another player's skin features in 1.21.9+
- fixed the entity render layer override setting not working in 1.21.9 - 26.1
- fixed an error during emissive or enchanted rendering permanently disabling EMF texture overrides (EMF #577)
- fixed an issue with the villager profession property on 1.21.5+
- fixed an issue where the villager profession property levels would not function correctly


[7.2.7]
- fixed the enchanted skin pixels feature not working properly in 1.21.9+
- improved memory usage for 1.21.9+
- translation updates

[7.2.6]
- improved performance of NBT property testing, also applies to the EMF NBT animation function

[7.2.5]
- reduced per frame allocations to improve performance

[7.2.4]
- fixed an issue with shoulder parrots that affected EMF
- added `usingShaders` property to vary textures and EMF models depending on iris shaders
- added `resourcepack` property to vary textures and EMF models depending on loaded resource-packs

[7.2.3]
- fixed several issues where third party mixins cancelling certain renders would mess up following renders
- fixed an issue with the French localization file

[7.2.2]
- re-added the 'id' field to all nbt property readings (field isn't usually present in loaded entity nbt)
- fixed captures that broke EMF texture overrides on 1.21.9 - 26.1
- updated to 26.3

[7.2.1]
- fixed crash on 26.1

[7.2]
- fixed the size property breaking with slimes in 26.2
- fixed various texture layer issues
- fixed various block entity issues
- fixed various issues affecting EMF
- fixed non .png textures registering as enchanted and emissive always

[7.1]
- Both EMF & ESF will need to update to be compatible with this version *(expect about half an hour for EMF to update)*
- fixed immediatelyfast compat on 26.1+
- fixed skin feature models not accounting for root transforms in player animations
- fixed ArrayIndexOutOfBoundsException crash on 26.1+
- fixed certain skin changing plugins not working with skin features in 1.21.4+

[7.0.13]
- fixed the player skin tool menu on 26.1
- fixed fabric api detection
- fixed skin feature part transforms

[7.0.12]
- fixed ETF causing issues with block and item textures in 26.1

[7.0.11]
- fixed ArrayIndexOutOfBoundsException crash

[7.0.9]
- added random entity properties `seedOffset` and `seedSource`
- removed certain OptiFine limitations on newer versions where they have been lifted

[7.0.8]
- neoforge 1.21.11
- fixed various issues with the skin tool and uploading on 1.21.11 specifically and some other versions
- fixed player skin enchanted pixel selections being inverted in 1.21.9+
- fixed a crash with block entities
- fixed the jacket/dress extension skin feature in 1.21.2+

[7.0.7]
- updated to 1.21.11

[7.0.6]
- fixed crash when clicking "Add ETF features to skin" in the skin tool
- fixed forge and neoforge crash, affecting EMF also, relating to checking loaded mods

[7.0.5]
- added a search bar to config screens with more than a dozen listings
- fixed 1.21.9 config lists appearing blank until scrolled
- fixed config titles being missing in 1.21.6+
- added missing config translation support for "Undo changes"

[7.0.2]
- fixed parrots on shoulders crashing the game
- fixed ArrayIndexOutOfBoundsException crash

[7.0.1]
- fixed crash with immediatelyfast
- bumped api number

[7.0.0]
- fixed entities in gui in 1.21.6+
- fixed extreme lag caused when un-leashing entities in 1.21.5+ caused by invalid leash data breaking nbt reading1.20
- fixed entity nbt tests in 1.21.5+
- changed nbt list testing behaviour allowing consistent behaviour with uses like `nbt.1.list.*` and `nbt.1.list.*.further.instructions` matching optifine
- reduce nbt crash log spam when entity is null
- large restructure of the source code
- first release for 1.20 in a while
- fixed a crash when illegal paths were enabled 
- fixed minecart random textures
- fixed several crashes