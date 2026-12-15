# The framework instantiates the module entry class reflectively.
-keep public class io.github.cch0928.cinematiccpufix.CpuFallbackModule {
    public <init>();
    public void on*(...);
}

-dontwarn io.github.libxposed.api.**
