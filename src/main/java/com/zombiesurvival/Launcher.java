package com.zombiesurvival;

/**
 * Standard launcher to bypass JavaFX runtime modularity check when running as a Fat JAR or direct CLI.
 */
public class Launcher {
    public static void main(String[] args) {
        Main.main(args);
    }
}

