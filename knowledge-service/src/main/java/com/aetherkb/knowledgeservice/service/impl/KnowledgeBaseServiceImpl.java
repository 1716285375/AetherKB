package com.aetherkb.knowledgeservice.service.impl;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.knowledgeservice.dto.CreateKBRequest;
import com.aetherkb.knowledgeservice.entity.KnowledgeBase;
import com.aetherkb.knowledgeservice.mapper.KnowledgeBaseMapper;
import com.aetherkb.knowledgeservice.service.KnowledgeBaseService;
import com.aetherkb.knowledgeservice.vo.KnowledgeBaseDetailVO;
import com.aetherkb.knowledgeservice.vo.KnowledgeBaseVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 知识库服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeBaseServiceImpl implements KnowledgeBaseService {

    private final KnowledgeBaseMapper knowledgeBaseMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createKnowledgeBase(CreateKBRequest request, Long userId) {
        log.info("创建知识库: name={}, userId={}", request.getName(), userId);

        // 创建知识库实体
        KnowledgeBase knowledgeBase = new KnowledgeBase();
        BeanUtils.copyProperties(request, knowledgeBase);
        knowledgeBase.setOwnerId(userId);
        knowledgeBase.setStatus(1); // 正常状态
        knowledgeBase.setDocCount(0);
        knowledgeBase.setChunkCount(0);
        knowledgeBase.setCreateTime(LocalDateTime.now());
        knowledgeBase.setUpdateTime(LocalDateTime.now());

        // 保存到数据库
        knowledgeBaseMapper.insert(knowledgeBase);

        log.info("知识库创建成功: id={}", knowledgeBase.getId());
        return knowledgeBase.getId();
    }

    @Override
    public List<KnowledgeBaseVO> listKnowledgeBases(Long userId, boolean publicOnly) {
        log.info("查询知识库列表: userId={}, publicOnly={}", userId, publicOnly);

        LambdaQueryWrapper<KnowledgeBase> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KnowledgeBase::getStatus, 1); // 只查询正常状态的

        if (publicOnly) {
            // 只查询公开的
            wrapper.eq(KnowledgeBase::getVisibility, 1);
        } else {
            // 查询用户的私有库和所有公开库
            wrapper.and(w -> w.eq(KnowledgeBase::getOwnerId, userId)
                    .or()
                    .eq(KnowledgeBase::getVisibility, 1));
        }

        wrapper.orderByDesc(KnowledgeBase::getCreateTime);

        List<KnowledgeBase> knowledgeBases = knowledgeBaseMapper.selectList(wrapper);

        // 转换为 VO
        return knowledgeBases.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    @Override
    public KnowledgeBaseDetailVO getKnowledgeBaseDetail(Long id, Long userId) {
        log.info("查询知识库详情: id={}, userId={}", id, userId);

        // 查询知识库
        KnowledgeBase knowledgeBase = knowledgeBaseMapper.selectById(id);
        if (knowledgeBase == null) {
            throw new BusinessException("知识库不存在");
        }

        // 权限校验：只有所有者或公开的知识库才能查看
        if (!knowledgeBase.getOwnerId().equals(userId) && knowledgeBase.getVisibility() == 0) {
            throw new BusinessException("无权访问该知识库");
        }

        // 检查是否已删除
        if (knowledgeBase.getStatus() == 0) {
            throw new BusinessException("知识库已删除");
        }

        // 转换为 DetailVO
        KnowledgeBaseDetailVO detailVO = new KnowledgeBaseDetailVO();
        BeanUtils.copyProperties(knowledgeBase, detailVO);

        return detailVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteKnowledgeBase(Long id, Long userId) {
        log.info("删除知识库: id={}, userId={}", id, userId);

        // 查询知识库
        KnowledgeBase knowledgeBase = knowledgeBaseMapper.selectById(id);
        if (knowledgeBase == null) {
            throw new BusinessException("知识库不存在");
        }

        // 权限校验：只有所有者才能删除
        if (!knowledgeBase.getOwnerId().equals(userId)) {
            throw new BusinessException("无权删除该知识库");
        }

        // 软删除：更新状态为 0
        knowledgeBase.setStatus(0);
        knowledgeBase.setUpdateTime(LocalDateTime.now());
        knowledgeBaseMapper.updateById(knowledgeBase);

        log.info("知识库删除成功: id={}", id);
        return true;
    }

    /**
     * 转换为 VO
     */
    private KnowledgeBaseVO convertToVO(KnowledgeBase knowledgeBase) {
        KnowledgeBaseVO vo = new KnowledgeBaseVO();
        BeanUtils.copyProperties(knowledgeBase, vo);
        return vo;
    }
}
