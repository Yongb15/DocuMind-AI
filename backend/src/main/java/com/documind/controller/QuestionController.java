package com.documind.controller;

import com.documind.dto.QuestionAnswerResponse;
import com.documind.dto.QuestionRequest;
import com.documind.service.QnaService;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    private final QnaService qnaService;

    public QuestionController(QnaService qnaService) {
        this.qnaService = qnaService;
    }

    /**
     * F-03: 질문 처리. AI 실패나 근거 없음도 이력에 저장되는 정상 결과이므로 201로 응답하고
     * 결과는 status로 구분한다 (D-36, CODE-001 B-4).
     */
    @PostMapping
    public ResponseEntity<QuestionAnswerResponse> ask(@RequestBody QuestionRequest request) {
        QuestionAnswerResponse response = qnaService.ask(request.question(), request.documentId());
        return ResponseEntity.created(URI.create("/api/questions/" + response.questionId())).body(response);
    }
}
