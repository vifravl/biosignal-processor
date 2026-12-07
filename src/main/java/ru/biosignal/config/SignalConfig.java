package ru.biosignal.config;
public final class SignalConfig {
    private SignalConfig() {}
    public static final double DEFAULT_FS = 250.0;
    public static final double LOW_HZ = 0.5;
    public static final double HIGH_HZ = 40.0;
    public static final double ARTIFACT_THRESHOLD_MV = 3.5;
    public static final double GUARD_SECONDS = 0.25;
    public static final double REFRACTORY_SECONDS = 0.25;
    public static final double R_EDGE_GUARD_SECONDS = 0.25;
    public static final double MIN_R_AMPLITUDE_MV = 0.25;
    public static final double FILTER_PAD_SECONDS = 3.0;
    public static final int MAX_SAMPLES = 250_000;
    public static final double MAX_FS = 10_000.0;
}
