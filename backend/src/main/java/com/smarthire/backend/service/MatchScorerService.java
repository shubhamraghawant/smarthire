package com.smarthire.backend.service;

import com.smarthire.backend.dto.AnalyzeResponse;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class MatchScorerService {

    private static final int TOP_MISSING_LIMIT = 10;

    private static final Set<String> STOPWORDS = Set.of(
            "a", "an", "the", "in", "of", "for", "with", "and", "or",
            "to", "is", "are", "that", "this", "we", "you", "be", "as",
            "at", "on", "by", "from", "our", "your", "will", "have",
            "has", "had", "not", "but", "can", "all", "was", "were",
            "they", "their", "its", "it", "do", "if", "so", "such",
            "use", "used", "using", "may", "also", "both", "any"
    );

    private static final Pattern WORD_PATTERN = Pattern.compile("[a-zA-Z0-9]{3,}");

    public AnalyzeResponse analyze(String jobDescription, String resumeSnapshot) {
        if (jobDescription == null || jobDescription.isBlank()) {
            return AnalyzeResponse.builder()
                    .matchScore(0)
                    .matchedSkills(Collections.emptyList())
                    .missingSkills(Collections.emptyList())
                    .suggestion("No job description provided for analysis.")
                    .build();
        }
        if (resumeSnapshot == null || resumeSnapshot.isBlank()) {
            return AnalyzeResponse.builder()
                    .matchScore(0)
                    .matchedSkills(Collections.emptyList())
                    .missingSkills(Collections.emptyList())
                    .suggestion("No resume snapshot provided. Add your resume text for AI analysis.")
                    .build();
        }

        // Extract keywords with frequency from job description without intermediate array splits
        Map<String, Long> jobKeywordFreq = extractKeywordFrequency(jobDescription);
        Set<String> resumeKeywords = extractKeywords(resumeSnapshot);

        List<String> matchedSkills = new ArrayList<>();
        // Min-heap of size TOP_MISSING_LIMIT keeps highest-frequency missing keywords in O(N log K)
        PriorityQueue<Map.Entry<String, Long>> topMissingHeap = new PriorityQueue<>(
                TOP_MISSING_LIMIT + 1,
                Map.Entry.<String, Long>comparingByValue()
                        .thenComparing(Map.Entry.<String, Long>comparingByKey().reversed())
        );

        for (Map.Entry<String, Long> entry : jobKeywordFreq.entrySet()) {
            String keyword = entry.getKey();
            if (resumeKeywords.contains(keyword)) {
                matchedSkills.add(keyword);
            } else {
                topMissingHeap.offer(entry);
                if (topMissingHeap.size() > TOP_MISSING_LIMIT) {
                    topMissingHeap.poll();
                }
            }
        }

        Collections.sort(matchedSkills);

        List<String> missingSkills = topMissingHeap.stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        int totalJobKeywords = jobKeywordFreq.size();
        int score = totalJobKeywords == 0 ? 0 :
                (int) Math.min(100, Math.round((double) matchedSkills.size() / totalJobKeywords * 100));

        String suggestion;
        if (score >= 70) {
            suggestion = "Strong match! Your profile aligns well with this role.";
        } else if (score >= 40) {
            String top3 = missingSkills.stream().limit(3).collect(Collectors.joining(", "));
            suggestion = "Moderate match. Consider highlighting: " + (top3.isEmpty() ? "relevant skills" : top3);
        } else {
            String top5 = missingSkills.stream().limit(5).collect(Collectors.joining(", "));
            suggestion = "Low match. Focus on acquiring: " + (top5.isEmpty() ? "skills from the job description" : top5);
        }

        return AnalyzeResponse.builder()
                .matchScore(score)
                .matchedSkills(matchedSkills)
                .missingSkills(missingSkills)
                .suggestion(suggestion)
                .build();
    }

    private Map<String, Long> extractKeywordFrequency(String text) {
        Map<String, Long> freq = new LinkedHashMap<>();
        Matcher matcher = WORD_PATTERN.matcher(text);
        while (matcher.find()) {
            String token = matcher.group().toLowerCase(Locale.ROOT);
            if (!STOPWORDS.contains(token)) {
                freq.merge(token, 1L, Long::sum);
            }
        }
        return freq;
    }

    private Set<String> extractKeywords(String text) {
        Set<String> keywords = new HashSet<>();
        Matcher matcher = WORD_PATTERN.matcher(text);
        while (matcher.find()) {
            String token = matcher.group().toLowerCase(Locale.ROOT);
            if (!STOPWORDS.contains(token)) {
                keywords.add(token);
            }
        }
        return keywords;
    }
}
