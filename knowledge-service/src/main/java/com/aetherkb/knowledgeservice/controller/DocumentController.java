package com.aetherkb.knowledgeservice.controller;

import com.aetherkb.common.dto.Result;
import com.aetherkb.knowledgeservice.service.DocumentService;
import com.aetherkb.knowledgeservice.vo.DocumentVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文档控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/knowledge/document")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    /**
     * 上传文档
     */
    @PostMapping("/upload")
    public Result<Long> uploadDocument(
            @RequestParam Long kbId,
            @RequestParam MultipartFile file,
            @RequestHeader("X-User-Id") Long userId) {
        log.info("收到上传文档请求: kbId={}, fileName={}, userId={}", 
                kbId, file.getOriginalFilename(), userId);
        Long docId = documentService.uploadDocument(kbId, file, userId);
        return Result.success(docId);
    }

    /**
     * 查询文档详情
     */
    @GetMapping("/{id}")
    public Result<DocumentVO> getDocumentDetail(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        log.info("查询文档详情: id={}, userId={}", id, userId);
        DocumentVO detail = documentService.getDocumentDetail(id, userId);
        return Result.success(detail);
    }

    /**
     * 查询文档列表
     */
    @GetMapping("/list")
    public Result<List<DocumentVO>> listDocuments(
            @RequestParam Long kbId,
            @RequestHeader("X-User-Id") Long userId) {
        log.info("查询文档列表: kbId={}, userId={}", kbId, userId);
        List<DocumentVO> list = documentService.listDocuments(kbId, userId);
        return Result.success(list);
    }

    /**
     * 删除文档
     */
    @DeleteMapping("/{id}")
    public Result<Boolean> deleteDocument(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        log.info("删除文档: id={}, userId={}", id, userId);
        boolean result = documentService.deleteDocument(id, userId);
        return Result.success(result);
    }
}
