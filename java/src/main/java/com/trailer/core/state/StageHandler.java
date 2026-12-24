// Обработчик этапа (расширение state machine)

package com.trailer.core.state;

public interface StageHandler {
    StageCode supportedStage();
    List<String> entryCriteria(TrailerProject project);
    List<String> exitCriteria(TrailerProject project);
}