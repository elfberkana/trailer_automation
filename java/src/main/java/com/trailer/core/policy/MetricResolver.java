public interface MetricResolver {
    double resolve(String metric, TrailerVersion version);
}