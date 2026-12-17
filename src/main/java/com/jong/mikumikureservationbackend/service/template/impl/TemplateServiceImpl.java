package com.jong.mikumikureservationbackend.service.template.impl;

import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.constant.TemplateSearchType;
import com.jong.mikumikureservationbackend.common.constant.TemplateType;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.template.TemplateProductTypeMapper;
import com.jong.mikumikureservationbackend.mapper.template.TemplateCharacterMapper;
import com.jong.mikumikureservationbackend.mapper.template.TemplateMakerMapper;
import com.jong.mikumikureservationbackend.mapper.template.TemplateMapper;
import com.jong.mikumikureservationbackend.mapper.template.TemplateSeriesMapper;
import com.jong.mikumikureservationbackend.mapper.template.TemplateShopMapper;
import com.jong.mikumikureservationbackend.service.template.TemplateService;
import com.jong.mikumikureservationbackend.vo.template.TemplateImportItemVO;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TemplateServiceImpl implements TemplateService {

    private final TemplateMapper templateMapper;
    private final TemplateShopMapper templateShopMapper;
    private final TemplateProductTypeMapper templateProductTypeMapper;
    private final TemplateSeriesMapper templateSeriesMapper;
    private final TemplateCharacterMapper templateCharacterMapper;
    private final TemplateMakerMapper templateMakerMapper;

    @Override
    public List<TemplateVO> getList(TemplateType templateType, TemplateSearchType searchType, String keyword) {
        String word = keyword == null ? "" : keyword.trim();
        TemplateSearchType type = searchType == null ? TemplateSearchType.NAME_ITEM : searchType;

        if (word.isEmpty()) {
            return addAllRows(templateMapper.selectAll(templateType, type, null));
        }

        word = word.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        List<TemplateVO> templates = templateMapper.selectAll(templateType, type, word);

        if (type == TemplateSearchType.NAME || templates.isEmpty()) {
            return templates;
        }

        Map<String, List<String>> matchedByTemplate = new LinkedHashMap<>();

        for (TemplateMatchedItemVO item : templateMapper.selectMatchedItems(word)) {
            matchedByTemplate.computeIfAbsent(templateKey(item.getTemplateType(), item.getTemplateId()), k -> new ArrayList<>()).add(item.getName());
        }

        for (TemplateVO template : templates) {
            template.setMatched(matchedByTemplate.get(templateKey(template.getTemplateType(), template.getTemplateId())));
        }

        return templates;
    }

    @Override
    public TemplatePreviewResponseVO preview(Long userId, TemplateType templateType, Long templateId) {
        TemplateVO template = findTarget(templateType, templateId);
        int addCount;
        List<TemplateSkippedItemVO> added;
        List<TemplateSkippedItemVO> skipped;

        switch (template.getTemplateType()) {
            case SHOP:
                addCount = templateShopMapper.selectAddCount(userId, templateId, null);
                added = templateShopMapper.selectAdded(userId, templateId, null);
                skipped = templateShopMapper.selectSkipped(userId, templateId, null);
                break;
            case PRODUCT_TYPE:
                addCount = templateProductTypeMapper.selectAddCount(userId, templateId, null);
                added = templateProductTypeMapper.selectAdded(userId, templateId, null);
                skipped = templateProductTypeMapper.selectSkipped(userId, templateId, null);
                break;
            case SERIES:
                addCount = templateSeriesMapper.selectAddCount(userId, templateId, null);
                added = templateSeriesMapper.selectAdded(userId, templateId, null);
                skipped = templateSeriesMapper.selectSkipped(userId, templateId, null);
                break;
            case CHARACTER:
                addCount = templateCharacterMapper.selectAddCount(userId, templateId, null);
                added = templateCharacterMapper.selectAdded(userId, templateId, null);
                skipped = templateCharacterMapper.selectSkipped(userId, templateId, null);
                break;
            case MAKER:
                addCount = templateMakerMapper.selectAddCount(userId, templateId, null);
                added = templateMakerMapper.selectAdded(userId, templateId, null);
                skipped = templateMakerMapper.selectSkipped(userId, templateId, null);
                break;
            default:
                throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }

        return new TemplatePreviewResponseVO(templateId, template.getName(), addCount, skipped.size(), groupItems(added), groupItems(skipped));
    }

    @Override
    @Transactional
    public TemplateImportResponseVO importTemplate(Long userId, TemplateType templateType, Long templateId) {
        TemplateVO template = findTarget(templateType, templateId);
        return importByType(userId, template.getTemplateType(), templateId, null);
    }

    @Override
    @Transactional
    public TemplateImportResponseVO importItems(Long userId, List<TemplateImportItemVO> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException(GlobalExceptionCode.BAD_REQUEST);
        }

        /* 같은 종류가 두 번 오거나 같은 id가 두 번 오면 템플릿에 든 개수와 비교, 건너뜀 수가 어긋나므로 종류별로 합쳐 거른다 */
        Map<TemplateType, LinkedHashSet<Long>> idsByType = new LinkedHashMap<>();

        for (TemplateImportItemVO item : items) {
            if (item == null || item.getTemplateType() == null || item.getIds() == null || item.getIds().isEmpty()) {
                throw new BusinessException(GlobalExceptionCode.BAD_REQUEST);
            }

            idsByType.computeIfAbsent(item.getTemplateType(), key -> new LinkedHashSet<>()).addAll(item.getIds());
        }

        /* 하나라도 없으면 아무것도 넣지 않도록 모든 종류를 먼저 검사한다 */
        for (Map.Entry<TemplateType, LinkedHashSet<Long>> entry : idsByType.entrySet()) {
            if (countTemplateItems(entry.getKey(), new ArrayList<>(entry.getValue())) != entry.getValue().size()) {
                throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
            }
        }

        int addedCount = 0;
        int skippedCount = 0;

        for (Map.Entry<TemplateType, LinkedHashSet<Long>> entry : idsByType.entrySet()) {
            TemplateImportResponseVO result = importByType(userId, entry.getKey(), null, new ArrayList<>(entry.getValue()));
            addedCount += result.getAddedCount();
            skippedCount += result.getSkippedCount();
        }

        return new TemplateImportResponseVO(addedCount, skippedCount);
    }

    /* 템플릿 하나(templateId), 종류 전체(둘 다 null), 항목 몇 개(ids)를 같은 순서로 가져온다 */
    private TemplateImportResponseVO importByType(Long userId, TemplateType templateType, Long templateId, List<Long> ids) {
        switch (templateType) {
            case SHOP:
                return importShop(userId, templateId, ids);
            case PRODUCT_TYPE:
                return importProductType(userId, templateId, ids);
            case SERIES:
                return importSeries(userId, templateId, ids);
            case CHARACTER:
                return importCharacter(userId, templateId, ids);
            case MAKER:
                return importMaker(userId, templateId, ids);
            default:
                throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }
    }

    /* 받은 ids 중 그 종류의 어느 템플릿에든 든 개수 */
    private int countTemplateItems(TemplateType templateType, List<Long> ids) {
        switch (templateType) {
            case SHOP:
                return templateShopMapper.selectTemplateItemCount(null, ids);
            case PRODUCT_TYPE:
                return templateProductTypeMapper.selectTemplateItemCount(null, ids);
            case SERIES:
                return templateSeriesMapper.selectTemplateItemCount(null, ids);
            case CHARACTER:
                return templateCharacterMapper.selectTemplateItemCount(null, ids);
            case MAKER:
                return templateMakerMapper.selectTemplateItemCount(null, ids);
            default:
                throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }
    }

    /* 가져오기는 복사가 아니라 템플릿에 든 항목을 내 목록에 연결하는 것이다.
       상위가 있는 종류는 순서가 같다: 상위 연결 → 상위의 기본 하위({상위명} 기타) 연결 → 제외 목록 → 없는 하위 연결 */
    private TemplateImportResponseVO importShop(Long userId, Long templateId, List<Long> ids) {
        templateShopMapper.insertGroups(userId, templateId, ids);
        templateShopMapper.insertDefaultItems(userId, templateId, ids);

        int skippedCount = templateShopMapper.selectSkipped(userId, templateId, ids).size();
        int addedCount = templateShopMapper.insertItems(userId, templateId, ids);

        return new TemplateImportResponseVO(addedCount, skippedCount);
    }

    private TemplateImportResponseVO importProductType(Long userId, Long templateId, List<Long> ids) {
        templateProductTypeMapper.insertGroups(userId, templateId, ids);
        templateProductTypeMapper.insertDefaultItems(userId, templateId, ids);

        int skippedCount = templateProductTypeMapper.selectSkipped(userId, templateId, ids).size();
        int addedCount = templateProductTypeMapper.insertItems(userId, templateId, ids);

        return new TemplateImportResponseVO(addedCount, skippedCount);
    }

    private TemplateImportResponseVO importSeries(Long userId, Long templateId, List<Long> ids) {
        templateSeriesMapper.insertGroups(userId, templateId, ids);
        templateSeriesMapper.insertDefaultItems(userId, templateId, ids);

        int skippedCount = templateSeriesMapper.selectSkipped(userId, templateId, ids).size();
        int addedCount = templateSeriesMapper.insertItems(userId, templateId, ids);

        return new TemplateImportResponseVO(addedCount, skippedCount);
    }

    private TemplateImportResponseVO importCharacter(Long userId, Long templateId, List<Long> ids) {
        templateCharacterMapper.insertGroups(userId, templateId, ids);
        templateCharacterMapper.insertDefaultItems(userId, templateId, ids);

        int skippedCount = templateCharacterMapper.selectSkipped(userId, templateId, ids).size();
        int addedCount = templateCharacterMapper.insertItems(userId, templateId, ids);

        return new TemplateImportResponseVO(addedCount, skippedCount);
    }

    private TemplateImportResponseVO importMaker(Long userId, Long templateId, List<Long> ids) {
        templateMakerMapper.insertGroups(userId, templateId, ids);
        templateMakerMapper.insertDefaultItems(userId, templateId, ids);

        int skippedCount = templateMakerMapper.selectSkipped(userId, templateId, ids).size();
        int addedCount = templateMakerMapper.insertItems(userId, templateId, ids);

        return new TemplateImportResponseVO(addedCount, skippedCount);
    }

    /* 미리보기, 가져오기 대상. templateId가 없으면 templateType의 "전체"(templateId null) */
    private TemplateVO findTarget(TemplateType templateType, Long templateId) {
        if (templateId == null) {
            if (templateType == null) {
                throw new BusinessException(GlobalExceptionCode.BAD_REQUEST);
            }

            TemplateVO all = new TemplateVO();
            all.setTemplateType(templateType);
            all.setName(allName(templateType));
            return all;
        }

        // templateId는 종류마다 따로 매겨져서 종류 없이는 템플릿 하나를 정할 수 없다
        if (templateType == null) {
            throw new BusinessException(GlobalExceptionCode.BAD_REQUEST);
        }

        TemplateVO template = templateMapper.selectById(templateType, templateId);

        if (template == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        return template;
    }

    private String templateKey(TemplateType templateType, Long templateId) {
        return templateType + ":" + templateId;
    }

    /* 목록(종류, 이름 순)에서 종류가 바뀌는 자리마다 "전체" 줄을 넣는다. 항목이 하나도 없는 종류에는 넣지 않는다 */
    private List<TemplateVO> addAllRows(List<TemplateVO> templates) {
        Map<TemplateType, Integer> countByType = new LinkedHashMap<>();

        for (TemplateVO row : templateMapper.selectAllItemCounts()) {
            countByType.put(row.getTemplateType(), row.getItemCount());
        }

        List<TemplateVO> result = new ArrayList<>();
        TemplateType previousType = null;

        for (TemplateVO template : templates) {
            Integer count = countByType.get(template.getTemplateType());

            if (template.getTemplateType() != previousType && count != null && count > 0) {
                TemplateVO all = new TemplateVO();
                all.setTemplateType(template.getTemplateType());
                all.setName(allName(template.getTemplateType()));
                all.setItemCount(count);
                result.add(all);
            }

            previousType = template.getTemplateType();
            result.add(template);
        }

        return result;
    }

    private String allName(TemplateType templateType) {
        switch (templateType) {
            case SHOP:
                return "전체 판매처";
            case PRODUCT_TYPE:
                return "전체 종류";
            case SERIES:
                return "전체 시리즈";
            case CHARACTER:
                return "전체 장르·캐릭터";
            case MAKER:
                return "전체 제조사";
            default:
                throw new BusinessException(GlobalExceptionCode.INTERNAL_ERROR);
        }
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

            items.add(new TemplateSkippedItemResponseVO(row.getId(), row.getName(), row.getDescription(), row.getThumbnailUrl()));
        }

        List<TemplateSkippedGroupVO> result = new ArrayList<>();

        for (Map.Entry<String, List<TemplateSkippedItemResponseVO>> entry : grouped.entrySet()) {
            result.add(new TemplateSkippedGroupVO(entry.getKey(), entry.getValue()));
        }

        return result;
    }
}
