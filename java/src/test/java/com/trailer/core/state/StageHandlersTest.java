package com.trailer.core.state;

import com.trailer.core.domain.*;
import com.trailer.core.policy.*;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class StageHandlersTest {

    private TrailerProject project() {
        return new TrailerProject("T", TrailerType.GAMEPLAY,
                LocalDate.now().plusDays(10));
    }

    private void fillBrief(TrailerProject p) {
        Brief b = new Brief(p.getId(), "goal", "aud",
                List.of("m"), 30.0, "tone", List.of());
        b.approve("producer");
        p.attachBrief(b);
    }

    private void fillScenario(TrailerProject p, String... required) {
        Scenario s = new Scenario(p.getId(), "1.0");
        s.addScene(new Scene(s.getId(), 1, 10.0, List.of(required), "desc"));
        p.addScenario(s);
    }

    private void fillAssets(TrailerProject p, Asset... assets) {
        AssetPackage pkg = new AssetPackage(p.getId(), "1.0");
        for (Asset a : assets) pkg.addAsset(a);
        p.addPackage(pkg);
    }

    // ---------- A1 ----------

    @Test
    void a1ExitOk() {
        TrailerProject p = project();
        fillBrief(p);
        fillScenario(p, "a1");
        p.addPlatformTarget("youtube");
        assertTrue(new StageA1Handler().exitCriteria(p).isEmpty());
    }

    @Test
    void a1ExitMissingBrief() {
        TrailerProject p = project();
        fillScenario(p, "a1");
        p.addPlatformTarget("youtube");
        assertFalse(new StageA1Handler().exitCriteria(p).isEmpty());
    }

    @Test
    void a1ExitUnapprovedBrief() {
        TrailerProject p = project();
        Brief b = new Brief(p.getId(), "goal", "aud",
                List.of("m"), 30.0, "tone", List.of());
        p.attachBrief(b); // не approve
        fillScenario(p, "a1");
        p.addPlatformTarget("youtube");
        assertTrue(new StageA1Handler().exitCriteria(p).stream()
                .anyMatch(x -> x.contains("not approved")));
    }

    @Test
    void a1ExitNoPlatforms() {
        TrailerProject p = project();
        fillBrief(p);
        fillScenario(p, "a1");
        assertTrue(new StageA1Handler().exitCriteria(p).stream()
                .anyMatch(x -> x.contains("Platform targets")));
    }

    // ---------- A2 ----------

    @Test
    void a2ExitOk() {
        TrailerProject p = project();
        fillScenario(p, "a1");
        GameplayAsset gp = new GameplayAsset("pkg", "u", Map.of(),
                null, "valid", "b1");
        SfxAsset sfx = new SfxAsset("pkg", "u", Map.of(),
                null, "valid", 48000);
        fillAssets(p, gp, sfx);
        assertTrue(new StageA2Handler().exitCriteria(p).isEmpty());
    }

    @Test
    void a2ExitNoGameplay() {
        TrailerProject p = project();
        fillScenario(p, "a1");
        SfxAsset sfx = new SfxAsset("pkg", "u", Map.of(),
                null, "valid", 48000);
        fillAssets(p, sfx);
        assertTrue(new StageA2Handler().exitCriteria(p).stream()
                .anyMatch(x -> x.contains("Gameplay")));
    }

    @Test
    void a2ExitBlockedByEmbargo() {
        TrailerProject p = project();
        fillScenario(p, "a1");
        GameplayAsset gp = new GameplayAsset("pkg", "u", Map.of(),
                Instant.now().plusSeconds(3600), "valid", "b1");
        SfxAsset sfx = new SfxAsset("pkg", "u", Map.of(),
                null, "valid", 48000);
        fillAssets(p, gp, sfx);
        assertTrue(new StageA2Handler().exitCriteria(p).stream()
                .anyMatch(x -> x.contains("Assets not ready")));
    }

    // ---------- A3 ----------

    @Test
    void a3ExitOk() {
        TrailerProject p = project();
        fillScenario(p, "a1");
        TrailerVersion draft = new TrailerVersion(p.getId(), "DRAFT",
                "u", new HashMap<>(Map.of("duration", 30.0)));
        draft.setAssetIds(List.of("a1"));
        p.addVersion(draft);
        assertTrue(new StageA3Handler().exitCriteria(p).isEmpty());
    }

    @Test
    void a3ExitIncompleteCoverage() {
        TrailerProject p = project();
        fillScenario(p, "a1", "a2");
        TrailerVersion draft = new TrailerVersion(p.getId(), "DRAFT",
                "u", new HashMap<>(Map.of("duration", 30.0)));
        draft.setAssetIds(List.of("a1")); // не хватает a2
        p.addVersion(draft);
        assertTrue(new StageA3Handler().exitCriteria(p).stream()
                .anyMatch(x -> x.contains("coverage")));
    }

    @Test
    void a3ExitNoDraft() {
        TrailerProject p = project();
        fillScenario(p, "a1");
        assertTrue(new StageA3Handler().exitCriteria(p).stream()
                .anyMatch(x -> x.contains("Draft version is missing")));
    }

    // ---------- A4 ----------

    @Test
    void a4ExitOk() {
        TrailerProject p = project();
        Map<String, Object> specs = new HashMap<>();
        specs.put("duration", 50.0); specs.put("bitrate", 8000);
        specs.put("width", 1920); specs.put("height", 1080);
        specs.put("fps", 60); specs.put("codec", "h264");
        specs.put("file_size", 50);
        TrailerVersion v = new TrailerVersion(p.getId(), "FINAL", "u", specs);
        v.approve();
        p.addVersion(v);

        List<QualityCriterion> criteria = List.of(
                new QualityCriterion(StageCode.A4, "dur", "duration",
                        60.0, 1.0, true));
        QualityGatePolicy qp = new DefaultQualityGatePolicy(
                new DefaultMetricResolver());
        assertTrue(new StageA4Handler(qp, criteria).exitCriteria(p).isEmpty());
    }

    @Test
    void a4ExitUnapprovedFinal() {
        TrailerProject p = project();
        Map<String, Object> specs = new HashMap<>();
        specs.put("duration", 50.0); specs.put("bitrate", 8000);
        specs.put("width", 1920); specs.put("height", 1080);
        specs.put("fps", 60); specs.put("codec", "h264");
        specs.put("file_size", 50);
        TrailerVersion v = new TrailerVersion(p.getId(), "FINAL", "u", specs);
        p.addVersion(v); // не approve
        QualityGatePolicy qp = new DefaultQualityGatePolicy(
                new DefaultMetricResolver());
        assertTrue(new StageA4Handler(qp, List.of()).exitCriteria(p).stream()
                .anyMatch(x -> x.contains("not approved")));
    }

    // ---------- A5 ----------

    @Test
    void a5EntryRequiresApprovedFinalAndPlatforms() {
        TrailerProject p = project();
        assertFalse(new StageA5Handler(new DefaultEmbargoPolicy())
                .entryCriteria(p).isEmpty());
    }

    @Test
    void a5ExitOk() {
        TrailerProject p = project();
        p.addPlatformTarget("youtube");
        Map<String, Object> specs = new HashMap<>();
        specs.put("duration", 50.0); specs.put("bitrate", 8000);
        specs.put("width", 1920); specs.put("height", 1080);
        specs.put("fps", 60); specs.put("codec", "h264");
        specs.put("file_size", 50);
        TrailerVersion v = new TrailerVersion(p.getId(), "FINAL", "u", specs);
        v.setAssetIds(List.of("a1"));
        v.approve();
        p.addVersion(v);
        p.addDelivery(new DeliveryPackage("d1", p.getId(), v.getId(),
                "youtube", true, List.of("f"), List.of()));
        assertTrue(new StageA5Handler(new DefaultEmbargoPolicy())
                .exitCriteria(p).isEmpty());
    }

    @Test
    void a5ExitMissingDelivery() {
        TrailerProject p = project();
        p.addPlatformTarget("youtube");
        TrailerVersion v = new TrailerVersion(p.getId(), "FINAL", "u",
                new HashMap<>(Map.of("duration", 50.0)));
        v.approve();
        p.addVersion(v);
        assertTrue(new StageA5Handler(new DefaultEmbargoPolicy())
                .exitCriteria(p).stream()
                .anyMatch(x -> x.contains("Delivery package missing")));
    }
}