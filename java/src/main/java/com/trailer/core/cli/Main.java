package com.trailer.core.cli;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.trailer.core.domain.*;
import com.trailer.core.policy.*;
import com.trailer.core.service.TrailerService;
import com.trailer.core.state.*;

import java.io.File;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

public class Main {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            printUsage();
            System.exit(2);
        }

        String cmd = args[0];
        String inputPath = null;
        for (int i = 1; i < args.length; i++) {
            if ("--input".equals(args[i]) && i + 1 < args.length) {
                inputPath = args[i + 1];
                i++;
            }
        }

        try {
            switch (cmd) {
                case "demo" -> runDemo();
                case "embargo-check" -> runEmbargoCheck(requireInput(inputPath));
                case "platform-check" -> runPlatformCheck(requireInput(inputPath));
                case "transition" -> runTransition(requireInput(inputPath));
                case "--help", "-h" -> printUsage();
                default -> {
                    System.err.println("Unknown command: " + cmd);
                    printUsage();
                    System.exit(2);
                }
            }
        } catch (Exception e) {
            System.err.println("ERROR: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }

    private static File requireInput(String path) {
        if (path == null) {
            throw new IllegalArgumentException("--input <file.json> is required");
        }
        File f = new File(path);
        if (!f.exists()) {
            throw new IllegalArgumentException("Input file not found: " + path);
        }
        return f;
    }

    private static void printUsage() {
        System.out.println("""
                Usage: java -jar trailer-core.jar <command> [--input <file.json>]

                Commands:
                  demo                          Run full A1->A5 scenario on in-memory data
                  embargo-check --input <file>  Apply DefaultEmbargoPolicy to JSON request
                  platform-check --input <file> Apply DefaultPlatformSpecPolicy to JSON request
                  transition --input <file>     Apply StageStateMachine.transition to JSON request

                JSON formats are defined in contracts/*.schema.json.
                """);
    }

    // ---------------------------------------------------------------------
    // demo: полный сценарий A1 -> A5
    // ---------------------------------------------------------------------

    private static void runDemo() throws Exception {
        // --- Подготовка данных ---
        TrailerProject project = new TrailerProject(
                "Demo Project", TrailerType.GAMEPLAY, LocalDate.now().plusDays(30));
        project.addPlatformTarget("youtube");
        project.addPlatformTarget("steam");

        // Brief (утверждён)
        Brief brief = new Brief(project.getId(),
                "Show gameplay and core loop",
                "core gamers 18-35",
                List.of("unique combat", "co-op"),
                120.0, "energetic", List.of("no spoilers"));
        brief.approve("producer");
        project.attachBrief(brief);

        // AssetPackage с материалами
        AssetPackage pkg = new AssetPackage(project.getId(), "1.0");
        GameplayAsset gameplay = new GameplayAsset(pkg.getId(),
                "s3://assets/gameplay.mp4", Map.of("fps", 60),
                null, "valid", "build-123");
        MusicAsset music = new MusicAsset(pkg.getId(),
                "s3://assets/music.wav", Map.of("bpm", 128),
                null, "valid", 48000);
        pkg.addAsset(gameplay);
        pkg.addAsset(music);
        project.addPackage(pkg);

        // Сценарий со сценами
        Scenario scenario = new Scenario(project.getId(), "1.0");
        Scene s1 = new Scene(scenario.getId(), 1, 30.0,
                List.of(gameplay.getId()), "opening");
        Scene s2 = new Scene(scenario.getId(), 2, 45.0,
                List.of(gameplay.getId(), music.getId()), "gameplay montage");
        scenario.addScene(s1);
        scenario.addScene(s2);
        project.addScenario(scenario);

        // Черновик с покрытием 100 %
        TrailerVersion draft = new TrailerVersion(project.getId(),
                "DRAFT", "s3://assets/draft.mp4",
                new HashMap<>(Map.of("duration", 75.0)));
        draft.setAssetIds(List.of(gameplay.getId(), music.getId()));
        project.addVersion(draft);

        // Финальная версия (утверждена позже, на A4)
        TrailerVersion finalVer = new TrailerVersion(project.getId(),
                "FINAL", "s3://assets/final.mp4",
                new HashMap<>(Map.of(
                        "width", 1920, "height", 1080,
                        "fps", 60, "codec", "h264",
                        "bitrate", 8000, "duration", 60.0,
                        "file_size", 50)));
        finalVer.setAssetIds(List.of(gameplay.getId(), music.getId()));
        project.addVersion(finalVer);

        // --- Инфраструктура ---
        StageTransitionRepository transitionRepo = new InMemoryStageTransitionRepository();
        RoleMatrix roleMatrix = new RoleMatrix();
        List<QualityCriterion> criteria = List.of(
                new QualityCriterion(StageCode.A4, "duration<=60",
                        "duration", 60.0, 1.0, true),
                new QualityCriterion(StageCode.A4, "bitrate>=6000",
                        "bitrate", 6000.0, 0.5, true)
        );
        EmbargoPolicy embargoPolicy = new DefaultEmbargoPolicy();
        PlatformSpecPolicy specPolicy = new DefaultPlatformSpecPolicy();
        QualityGatePolicy qualityPolicy =
                new DefaultQualityGatePolicy(new DefaultMetricResolver());

        List<StageHandler> handlers = List.of(
                new StageA1Handler(),
                new StageA2Handler(),
                new StageA3Handler(),
                new StageA4Handler(qualityPolicy, criteria),
                new StageA5Handler(embargoPolicy)
        );
        StageStateMachine sm = new StageStateMachine(
                handlers, transitionRepo, roleMatrix);
        TrailerService service = new TrailerService(
                sm, embargoPolicy, specPolicy, qualityPolicy);

        // --- Прогон A1 -> A5 ---
        System.out.println("=== Demo: A1 -> A5 ===");

        step(sm, project, StageCode.A2, "producer", "PRODUCER");
        step(sm, project, StageCode.A3, "director", "DIRECTOR");
        step(sm, project, StageCode.A4, "editor", "EDITOR");

        // На A4 нужно утвердить финальную версию до перехода в A5
        finalVer.approve();
        step(sm, project, StageCode.A5, "marketing", "MARKETER");

        // На A5 собираем доставки
        Map<String, PlatformSpec> specs = Map.of(
                "youtube", new PlatformSpec("youtube", 120.0,
                        List.of(new Resolution(1920, 1080)),
                        List.of("16:9"), List.of(30, 60),
                        List.of("h264"), 10000, 200),
                "steam", new PlatformSpec("steam", 60.0,
                        List.of(new Resolution(1920, 1080)),
                        List.of("16:9"), List.of(30, 60),
                        List.of("h264"), 8000, 100)
        );
        List<DeliveryPackage> deliveries = service.buildDelivery(
                finalVer, specs, List.of("s3://assets/final.mp4"));
        for (DeliveryPackage d : deliveries) {
            project.addDelivery(d);
            System.out.println("  delivery[" + d.getPlatform() + "] valid="
                    + d.isSpecValid() + " errors=" + d.getErrors());
        }

        // Эмбарго на ассеты финальной версии
        Map<String, Asset> assetsById = Map.of(
                gameplay.getId(), gameplay,
                music.getId(), music);
        PolicyResult embargo = service.checkEmbargo(
                finalVer.getAssetIds(), assetsById, Map.of(), "youtube");
        System.out.println("  embargo allowed=" + embargo.allowed()
                + " reasons=" + embargo.reasons());

        // История переходов
        System.out.println("--- Transition history ---");
        for (StageTransition t : sm.history(project.getId())) {
            System.out.println("  " + t.getFrom() + " -> " + t.getTo()
                    + " [" + t.getDecision() + "] by " + t.getActorId()
                    + " (" + t.getActorRole() + ")");
        }

        System.out.println("Current stage: " + project.getCurrentStage());
        System.out.println("Project status: " + project.getStatus());
    }

    private static void step(StageStateMachine sm, TrailerProject project,
                             StageCode to, String actorId, String actorRole) {
        StageCode from = project.getCurrentStage();
        PolicyResult r = sm.transition(project, to, actorId, actorRole, "demo");
        System.out.println("  " + from + " -> " + to
                + " allowed=" + r.allowed() + " reasons=" + r.reasons());
        if (!r.allowed()) {
            throw new IllegalStateException(
                    "Transition to " + to + " failed: " + r.reasons());
        }
    }

    // ---------------------------------------------------------------------
    // embargo-check
    // ---------------------------------------------------------------------

    private static void runEmbargoCheck(File input) throws Exception {
        JsonNode req = MAPPER.readTree(input);
        // Ожидаемый формат: { assetIds: [...], platform: "...", date: "..." }
        List<String> assetIds = new ArrayList<>();
        req.path("assetIds").forEach(n -> assetIds.add(n.asText()));
        String platform = req.path("platform").asText("youtube");
        Instant date = req.has("date")
                ? Instant.parse(req.path("date").asText())
                : Instant.now();

        EmbargoPolicy policy = new DefaultEmbargoPolicy();
        PolicyResult result = policy.apply(
                new EmbargoContext(assetIds, Map.of(), Map.of(), platform, date));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("allowed", result.allowed());
        out.put("reasons", result.reasons());
        System.out.println(MAPPER.writeValueAsString(out));
    }

    // ---------------------------------------------------------------------
    // platform-check
    // ---------------------------------------------------------------------

    private static void runPlatformCheck(File input) throws Exception {
        JsonNode req = MAPPER.readTree(input);
        // Ожидаемый формат:
        // { versionId, projectId, kind, specs: {...}, platformSpec: {...} }
        Map<String, Object> specs = new HashMap<>();
        req.path("specs").fields().forEachRemaining(e -> {
            JsonNode v = e.getValue();
            if (v.isNumber()) {
                specs.put(e.getKey(), v.numberValue());
            } else {
                specs.put(e.getKey(), v.asText());
            }
        });

        TrailerVersion version = new TrailerVersion(
                req.path("projectId").asText(),
                req.path("kind").asText("FINAL"),
                "uri", specs);

        JsonNode ps = req.path("platformSpec");
        PlatformSpec spec = new PlatformSpec(
                ps.path("platform").asText(),
                ps.path("maxDuration").asDouble(),
                List.of(new Resolution(
                        ps.path("resolution").path("width").asInt(),
                        ps.path("resolution").path("height").asInt())),
                List.of(ps.path("aspectRatio").asText("16:9")),
                List.of(ps.path("fps").asInt(60)),
                List.of(ps.path("codec").asText("h264")),
                ps.path("maxBitrate").asInt(),
                ps.path("maxFileSize").asInt());

        PolicyResult result = new DefaultPlatformSpecPolicy().validate(version, spec);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("allowed", result.allowed());
        out.put("reasons", result.reasons());
        System.out.println(MAPPER.writeValueAsString(out));
    }

    // ---------------------------------------------------------------------
    // transition
    // ---------------------------------------------------------------------

    private static void runTransition(File input) throws Exception {
        JsonNode req = MAPPER.readTree(input);
        String toStage = req.path("toStage").asText();
        String actorId = req.path("actorId").asText("cli");
        String actorRole = req.path("actorRole").asText("PRODUCER");

        // In-memory проект с текущим этапом из запроса
        String currentStage = req.path("currentStage").asText("A1");
        TrailerProject project = new TrailerProject(
                "cli-project", TrailerType.GAMEPLAY, LocalDate.now());
        // Проставляем текущий этап (в демо-режиме допускаем мутацию)
        StageCode cur = StageCode.valueOf(currentStage);
        while (project.getCurrentStage().ordinal() < cur.ordinal()) {
            project.advanceTo(StageCode.values()[project.getCurrentStage().ordinal() + 1]);
        }

        List<StageHandler> handlers = List.of(
                new StageA1Handler(), new StageA2Handler(),
                new StageA3Handler(),
                new StageA4Handler(
                        new DefaultQualityGatePolicy(new DefaultMetricResolver()),
                        List.of()),
                new StageA5Handler(new DefaultEmbargoPolicy())
        );
        StageStateMachine sm = new StageStateMachine(
                handlers,
                new InMemoryStageTransitionRepository(),
                new RoleMatrix());

        PolicyResult result = sm.transition(
                project, StageCode.valueOf(toStage),
                actorId, actorRole,
                req.path("comment").asText(""));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("allowed", result.allowed());
        out.put("reasons", result.reasons());
        out.put("newStage", project.getCurrentStage().name());
        System.out.println(MAPPER.writeValueAsString(out));
    }
}