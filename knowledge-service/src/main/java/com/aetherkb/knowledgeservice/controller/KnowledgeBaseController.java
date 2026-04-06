package com.aetherkb.knowledgeservice.controller;

import com.aetherkb.common.dto.Result;
import com.aetherkb.knowledgeservice.dto.CreateKBRequest;
import com.aetherkb.knowledgeservice.service.KnowledgeBaseService;
import com.aetherkb.knowledgeservice.vo.KnowledgeBaseDetailVO;
import com.aetherkb.knowledgeservice.vo.KnowledgeBaseVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 知识库控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/knowledge/base")
@RequiredArgsConstructor
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    /**
     * 创建知识库
     */
    @PostMapping("/create")
    public Result<Long> createKnowledgeBase(
            @Valid @RequestBody CreateKBRequest request,
            @RequestHeader("X-User-Id") Long userId) {
        log.info("收到创建知识库请求: name={}, userId={}", request.getName(), userId);
        Long kbId = knowledgeBaseService.createKnowledgeBase(request, userId);
        return Result.success(kbId);
    }

    /**
     * 查询知识库列表
     */
    @GetMapping("/list")
    public Result<List<KnowledgeBaseVO>> listKnowledgeBases(
            @RequestParam(required = false, defaultValue = "false") boolean publicOnly,
            @RequestHeader("X-User-Id") Long userId) {
        log.info("查询知识库列表: userId={}, publicOnly={}", userId, publicOnly);
        List<KnowledgeBaseVO> list = knowledgeBaseService.listKnowledgeBases(userId, publicOnly);
        return Result.success(list);
    }

    /**
     * 查询知识库详情
     */
    @GetMapping("/{id}")
    public Result<KnowledgeBaseDetailVO> getKnowledgeBaseDetail(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        log.info("查询知识库详情: id={}, userId={}", id, userId);
        KnowledgeBaseDetailVO detail = knowledgeBaseService.getKnowledgeBaseDetail(id, userId);
        return Result.success(detail);
    }

    /**
     * 删除知识库
     */
    @DeleteMapping("/{id}")
    public Result<Boolean> deleteKnowledgeBase(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        log.info("删除知识库: id={}, userId={}", id, userId);
        boolean result = knowledgeBaseService.deleteKnowledgeBase(id, userId);
        return Result.success(result);
    }
}
