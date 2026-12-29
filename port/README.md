# One code base, several Minecraft versions

Minecraft 26.2 and 26.3 take the code as it is. 26.4 rebuilt how screens, slots and buttons are drawn, so for 26.4 the code is
adjusted on the fly, right before it is compiled (see `port.gradle`):

1. `rules.txt`: small replacements (a class that got a new name, a method that takes other things).
2. `26.4/shared`: little classes that offer the old way of drawing on top of the new one. A mod only gets the ones it uses.
3. `26.4/<mod>`: files that take the place of the ones with the same name, for what is really different.

The code itself stays untouched. To see what comes out: `<mod>/build/port/main`.
