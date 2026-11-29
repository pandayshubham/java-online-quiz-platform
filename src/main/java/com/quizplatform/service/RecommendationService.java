package com.quizplatform.service;

import com.quizplatform.model.report.SmartRecommendation;
import java.util.List;

/**
 * Generates personalized study and pacing recommendations from participant attempt data.
 */
public interface RecommendationService {

    List<SmartRecommendation> getParticipantRecommendations(int participantId);
}
