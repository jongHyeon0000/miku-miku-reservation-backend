package com.jong.mikumikureservationbackend.service.template.impl;

import com.jong.mikumikureservationbackend.common.constant.CategoryConstant;
import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.constant.TemplateSearchType;
import com.jong.mikumikureservationbackend.common.constant.TemplateType;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.template.TemplateFigureTypeMapper;
import com.jong.mikumikureservationbackend.mapper.template.TemplateGenreCharacterMapper;
import com.jong.mikumikureservationbackend.mapper.template.TemplateMakerMapper;
import com.jong.mikumikureservationbackend.mapper.template.TemplateMapper;
import com.jong.mikumikureservationbackend.mapper.template.TemplateSeriesMapper;
import com.jong.mikumikureservationbackend.mapper.template.TemplateShopMapper;
import com.jong.mikumikureservationbackend.service.template.TemplateService;
import com.jong.mikumikureservationbackend.vo.template.TemplateImportResponseVO;
import com.jong.mikumikureservationbackend.vo.template.TemplateMatchedItemVO;
import com.jong.mikumikureservationbackend.vo.template.TemplatePreviewResponseVO;
import com.jong.mikumikureservationbackend.vo.template.TemplateSkippedGroupVO;
import com.jong.mikumikureservationbackend.vo.template.TemplateSkippedItemResponseVO;
import com.jong.mikumikureservationbackend.vo.template.TemplateSkippedItemVO;
import com.jong.mikumikureservationbackend.vo.template.TemplateVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TemplateServiceImpl implements TemplateService {

    private final TemplateMapper templateMapper;
    private final TemplateShopMapper templateShopMapper;
    private final TemplateFigureTypeMapper templateFigureTypeMapper;
    private final TemplateSeriesMapper templateSeriesMapper;
    private final TemplateGenreCharacterMapper templateGenreCharacterMapper;
    private final TemplateMakerMapper templateMakerMapper;

    @Override
    public List<TemplateVO> getList(TemplateType templateType, TemplateSearchType searchType, String keyword) {
        String word = keyword == null ? "" : keyword.trim();
        TemplateSearchType type = searchType == null ? TemplateSearchType.NAME_ITEM : searchType;

        if (word.isEmpty()) {
            return templateMapper.selectAll(templateType, type, null);
        }

        word = word.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        List<TemplateVO> templates = templateMapper.selectAll(templateType, type, word);

        if (type == TemplateSearchType.NAME || templates.isEmpty()) {
            return templates;
        }

        Map<Long, List<String>> matchedByTemplate = new LinkedHashMap<>();

        for (TemplateMatchedItemVO item : templateMapper.selectMatchedItems(word)) {
            matchedByTemplate.computeIfAbsent(item.getTemplateId(), k -> new ArrayList<>()).add(item.getName());
        }

        for (TemplateVO template : templates) {
            template.setMatched(matchedByTemplate.get(template.getTemplateId()));
        }

        return templates;
    }

    @Override
    public TemplatePreviewResponseVO preview(Long userId, Long templateId) {
        TemplateVO template = find(templateId);
        int addCount;
        List<TemplateSkippedItemVO> added;
        List<TemplateSkippedItemVO> skipped;

        switch (template.getTemplateType()) {
            case SHOP:
                addCount = templateShopMapper.selectAddCount(userId, templateId);
                added = templateShopMapper.selectAdded(userId, templateId);
                skipped = templateShopMapper.selectSkipped(userId, templateId);
                break;
            case FIGURE_TYPE:
                addCount = templateFigureTypeMapper.selectAddCount(userId, templateId);
                added = templateFigureTypeMapper.selectAdded(userId, templateId);
                skipped = templateFigureTypeMapper.selectSkipped(userId, templateId);
                break;
            case SERIES:
                addCount = templateSeriesMapper.selectAddCount(userId, templateId);
                added = templateSeriesMapper.selectAdded(userId, templateId);
                skipped = templateSeriesMapper.selectSkipped(userId, templateId);
                break;
            case GENRE_CHARACTER:
                addCount = templateGenreCharacterMapper.selectAddCount(userId, templateId);
                added = templateGenreCharacterMapper.selectAdded(userId, templateId);
                skipped = templateGenreCharacterMapper.selectSkipped(userId, templateId);
                break;
            case MAKER:
                addCount = templateMakerMapper.selectAddCount(userId, templateId);
                added = templateMakerMapper.selectAdded(userId, templateId);
                skipped = templateMakerMapper.selectSkipped(userId, templateId);
                break;
            default:
                throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        return new TemplatePreviewResponseVO(templateId, template.getName(), addCount, skipped.size(), groupItems(added), groupItems(skipped));
    }

    @Override
    @Transactional
    public TemplateImportResponseVO importTemplate(Long userId, Long templateId) {
        TemplateVO template = find(templateId);

        switch (template.getTemplateType()) {
            case SHOP:
                return importShop(userId, templateId);
            case FIGURE_TYPE:
                return importFigureType(userId, templateId);
            case SERIES:
                return importSeries(userId, templateId);
            case GENRE_CHARACTER:
                return importGenreCharacter(userId, templateId);
            case MAKER:
                return importMaker(userId, templateId);
            default:
                throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }
    }

    /* 가져오기는 복사가 아니라 템플릿에 든 마스터 항목을 내 목록에 연결하는 것이다.
       상위가 있는 종류는 순서가 같다: 상위 연결 → 상위의 기본 하위(기타) 연결 → 제외 목록 → 없는 하위 연결 */
    private TemplateImportResponseVO importShop(Long userId, Long templateId) {
        templateShopMapper.insertGroups(userId, templateId);
        templateShopMapper.insertDefaultItems(userId, templateId, CategoryConstant.DEFAULT_NAME);

        int skippedCount = templateShopMapper.selectSkipped(userId, templateId).size();
        int addedCount = templateShopMapper.insertItems(userId, templateId);

        return new TemplateImportResponseVO(addedCount, skippedCount);
    }

    private TemplateImportResponseVO importFigureType(Long userId, Long templateId) {
        templateFigureTypeMapper.insertGroups(userId, templateId);
        templateFigureTypeMapper.insertDefaultItems(userId, templateId, CategoryConstant.DEFAULT_NAME);

        int skippedCount = templateFigureTypeMapper.selectSkipped(userId, templateId).size();
        int addedCount = templateFigureTypeMapper.insertItems(userId, templateId);

        return new TemplateImportResponseVO(addedCount, skippedCount);
    }

    private TemplateImportResponseVO importSeries(Long userId, Long templateId) {
        templateSeriesMapper.insertGroups(userId, templateId);
        templateSeriesMapper.insertDefaultItems(userId, templateId, CategoryConstant.DEFAULT_NAME);

        int skippedCount = templateSeriesMapper.selectSkipped(userId, templateId).size();
        int addedCount = templateSeriesMapper.insertItems(userId, templateId);

        return new TemplateImportResponseVO(addedCount, skippedCount);
    }

    private TemplateImportResponseVO importGenreCharacter(Long userId, Long templateId) {
        templateGenreCharacterMapper.insertGroups(userId, templateId);
        templateGenreCharacterMapper.insertDefaultItems(userId, templateId, CategoryConstant.DEFAULT_NAME);

        int skippedCount = templateGenreCharacterMapper.selectSkipped(userId, templateId).size();
        int addedCount = templateGenreCharacterMapper.insertItems(userId, templateId);

        return new TemplateImportResponseVO(addedCount, skippedCount);
    }

    private TemplateImportResponseVO importMaker(Long userId, Long templateId) {
        templateMakerMapper.insertGroups(userId, templateId);
        templateMakerMapper.insertDefaultItems(userId, templateId, CategoryConstant.DEFAULT_NAME);

        int skippedCount = templateMakerMapper.selectSkipped(userId, templateId).size();
        int addedCount = templateMakerMapper.insertItems(userId, templateId);

        return new TemplateImportResponseVO(addedCount, skippedCount);
    }

    private TemplateVO find(Long templateId) {
        TemplateVO template = templateMapper.selectById(templateId);

        if (template == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return template;
    }

    /* 추가, 제외 항목을 상위 그룹 이름별로 묶는다 (조회 순서 유지) */
    private List<TemplateSkippedGroupVO> groupItems(List<TemplateSkippedItemVO> rows) {
        Map<String, List<TemplateSkippedItemResponseVO>> grouped = new LinkedHashMap<>();

        for (TemplateSkippedItemVO row : rows) {
            List<TemplateSkippedItemResponseVO> items = grouped.get(row.getGroupName());

            if (items == null) {
                items = new ArrayList<>();
                grouped.put(row.getGroupName(), items);
            }

            items.add(new TemplateSkippedItemResponseVO(row.getName(), row.getDescription(), row.getThumbnailUrl()));
        }

        List<TemplateSkippedGroupVO> result = new ArrayList<>();

        for (Map.Entry<String, List<TemplateSkippedItemResponseVO>> entry : grouped.entrySet()) {
            result.add(new TemplateSkippedGroupVO(entry.getKey(), entry.getValue()));
        }

        return result;
    }
}
