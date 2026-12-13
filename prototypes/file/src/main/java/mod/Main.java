package mod;

import net.minecraft.util.Mth;

public class Main {
    public static void main(String[] args) {
        // Go to smallestEncompassingPowerOfTwo to see Minecraft's decompiled source.
        System.out.println(Mth.smallestEncompassingPowerOfTwo(100));
        // SIN is private, and opened up by accesstransformer.cfg.
        System.out.println(Mth.SIN.length);
    }
}
