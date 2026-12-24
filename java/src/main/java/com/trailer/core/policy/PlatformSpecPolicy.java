public interface PlatformSpecPolicy {
    PolicyResult validate(TrailerVersion version, PlatformSpec spec);
}