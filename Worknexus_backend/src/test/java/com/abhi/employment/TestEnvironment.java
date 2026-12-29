package com.abhi.employment;

public final class TestEnvironment {
    private TestEnvironment() {
    }

    public static String worknexusSetting(String name) {
        String current = System.getenv("WORKNEXUS_" + name);
        return current != null ? current : System.getenv("EMS_" + name);
    }
}
