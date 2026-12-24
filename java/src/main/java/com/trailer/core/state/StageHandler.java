// Обработчик этапа (расширение state machine)

public interface StageHandler {
    StageCode supportedStage();
    List<String> entryCriteria(TrailerProject project);
    List<String> exitCriteria(TrailerProject project);
}