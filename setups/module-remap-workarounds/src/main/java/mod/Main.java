package mod;

import fake.moduleremapworkarounds.Minecraft;
import fake.moduleremapworkarounds.Player;

public class Main {
    public static void main(String[] args) {
        // Go to hello(). If you see SOURCES_ATTACHED and Player there, the remapped sources are attached.
        System.out.println(Minecraft.hello(new Player("module-remap-workarounds")));
    }
}
