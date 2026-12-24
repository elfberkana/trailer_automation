// Обработчик этапа (расширение state machine)

package com.trailer.core.state;

import com.trailer.core.domain.StageCode;
import com.trailer.core.domain.TrailerProject;

import java.util.List;

public interface StageHandler {
    StageCode supportedStage();
    List<String> entryCriteria(TrailerProject project);
    List<String> exitCriteria(TrailerProject project);
}