package com.jong.mikumikureservationbackend.service.figure.impl;

import com.jong.mikumikureservationbackend.common.constant.FigureStatus;
import com.jong.mikumikureservationbackend.common.constant.GlobalExceptionCode;
import com.jong.mikumikureservationbackend.common.constant.ThumbnailTarget;
import com.jong.mikumikureservationbackend.common.exception.BusinessException;
import com.jong.mikumikureservationbackend.mapper.figure.FigureCharacterMapper;
import com.jong.mikumikureservationbackend.mapper.figure.FigureEditorImageMapper;
import com.jong.mikumikureservationbackend.mapper.figure.FigureMapper;
import com.jong.mikumikureservationbackend.mapper.figure.FigureSeriesMapper;
import com.jong.mikumikureservationbackend.mapper.category.character.CharacterMapper;
import com.jong.mikumikureservationbackend.mapper.category.maker.MakerMapper;
import com.jong.mikumikureservationbackend.mapper.category.series.SeriesMapper;
import com.jong.mikumikureservationbackend.mapper.category.shop.ShopMapper;
import com.jong.mikumikureservationbackend.mapper.category.producttype.ProductTypeMapper;
import com.jong.mikumikureservationbackend.service.editor.EditorImageService;
import com.jong.mikumikureservationbackend.service.figure.FigureService;
import com.jong.mikumikureservationbackend.service.notification.NotificationService;
import com.jong.mikumikureservationbackend.service.thumbnail.ThumbnailImageService;
import com.jong.mikumikureservationbackend.vo.figure.FigureVO;
import com.jong.mikumikureservationbackend.vo.figure.response.FigureResponseVO;
import com.jong.mikumikureservationbackend.vo.figure.request.FigureSaveRequestVO;
import com.jong.mikumikureservationbackend.vo.category.character.CharacterVO;
import com.jong.mikumikureservationbackend.vo.category.series.SeriesVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FigureServiceImpl implements FigureService {

    private final FigureMapper figureMapper;
    private final FigureSeriesMapper figureSeriesMapper;
    private final FigureCharacterMapper figureCharacterMapper;
    private final FigureEditorImageMapper figureEditorImageMapper;
    private final ProductTypeMapper productTypeMapper;
    private final ShopMapper shopMapper;
    private final MakerMapper makerMapper;
    private final SeriesMapper seriesMapper;
    private final CharacterMapper characterMapper;
    private final EditorImageService editorImageService;
    private final ThumbnailImageService thumbnailImageService;
    private final NotificationService notificationService;

    @Override
    public List<FigureResponseVO> getList(Long userId) {
        List<FigureResponseVO> figures = figureMapper.selectList(userId);

        if (figures.isEmpty()) {
            return figures;
        }

        List<Long> figureIds = new ArrayList<>();

        for (FigureResponseVO figure : figures) {
            figureIds.add(figure.getFigureId());
        }

        Map<Long, List<SeriesVO>> seriesByFigure = new HashMap<>();

        for (SeriesVO series : figureSeriesMapper.selectByFigureIds(userId, figureIds)) {
            seriesByFigure.computeIfAbsent(series.getFigureId(), key -> new ArrayList<>()).add(series);
        }

        Map<Long, List<CharacterVO>> charactersByFigure = new HashMap<>();

        for (CharacterVO character : figureCharacterMapper.selectByFigureIds(userId, figureIds)) {
            charactersByFigure.computeIfAbsent(character.getFigureId(), key -> new ArrayList<>()).add(character);
        }
        for (FigureResponseVO figure : figures) {
            figure.setSeries(seriesByFigure.getOrDefault(figure.getFigureId(), new ArrayList<>()));
            figure.setCharacters(charactersByFigure.getOrDefault(figure.getFigureId(), new ArrayList<>()));
        }

        return figures;
    }

    @Override
    public FigureResponseVO getDetail(Long userId, Long figureId) {
        FigureResponseVO figure = figureMapper.selectDetailById(userId, figureId);

        if (figure == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        List<Long> figureIds = Collections.singletonList(figureId);

        figure.setSeries(figureSeriesMapper.selectByFigureIds(userId, figureIds));
        figure.setCharacters(figureCharacterMapper.selectByFigureIds(userId, figureIds));

        return figure;
    }

    @Override
    public FigureResponseVO getListItem(Long userId, Long figureId) {
        FigureResponseVO figure = figureMapper.selectListById(userId, figureId);

        if (figure == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        List<Long> figureIds = Collections.singletonList(figureId);

        figure.setSeries(figureSeriesMapper.selectByFigureIds(userId, figureIds));
        figure.setCharacters(figureCharacterMapper.selectByFigureIds(userId, figureIds));

        return figure;
    }

    @Override
    @Transactional
    public FigureResponseVO create(Long userId, FigureSaveRequestVO request) {
        FigureStatus status = request.getStatus() == null ? FigureStatus.CART : request.getStatus();

        if (status != FigureStatus.CART && status != FigureStatus.UNPURCHASED) {
            throw new BusinessException(GlobalExceptionCode.BAD_REQUEST, "등록 시 상태는 CART 또는 UNPURCHASED만 가능합니다");
        }

        List<Long> seriesIds = distinct(request.getSeriesIds());
        List<Long> characterIds = distinct(request.getCharacterIds());

        checkCategories(userId, request.getProductTypeId(), request.getShopId(), request.getMakerId(),
                seriesIds, characterIds);
        editorImageService.checkNoBase64(request.getDescription());

        request.setName(request.getName().trim());
        request.setDeliveryMonth(firstDayOfMonth(request.getDeliveryMonth()));
        figureMapper.insert(userId, status, request);

        Long figureId = figureMapper.selectLastInsertId();

        figureSeriesMapper.insertAll(userId, figureId, seriesIds);
        figureCharacterMapper.insertAll(userId, figureId, characterIds);
        linkEditorImages(userId, figureId, request.getDescription());

        if (status == FigureStatus.UNPURCHASED) {
            notificationService.createDeadlineIfStageToday(userId, figureId, request.getName(), status, request.getReservationDeadline());
        }

        return getListItem(userId, figureId);
    }

    @Override
    @Transactional
    public FigureResponseVO update(Long userId, Long figureId, FigureSaveRequestVO request) {
        FigureVO current = figureMapper.selectCurrentStatus(userId, figureId);

        if (current == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        List<Long> seriesIds = distinct(request.getSeriesIds());
        List<Long> characterIds = distinct(request.getCharacterIds());

        checkCategories(userId, request.getProductTypeId(), request.getShopId(), request.getMakerId(),
                seriesIds, characterIds);
        editorImageService.checkNoBase64(request.getDescription());

        request.setName(request.getName().trim());
        request.setDeliveryMonth(firstDayOfMonth(request.getDeliveryMonth()));
        figureMapper.update(userId, figureId, request);
        figureSeriesMapper.deleteByFigure(userId, figureId);
        figureSeriesMapper.insertAll(userId, figureId, seriesIds);
        figureCharacterMapper.deleteByFigure(userId, figureId);
        figureCharacterMapper.insertAll(userId, figureId, characterIds);
        figureEditorImageMapper.deleteByFigure(userId, figureId);
        linkEditorImages(userId, figureId, request.getDescription());

        // 예약마감일이 실제로 바뀐 미구매 상품만. 그대로인데 다시 만들면 그날 새벽 스케줄러가 만든 알림과 겹친다
        if (current.getStatus() == FigureStatus.UNPURCHASED
                && !Objects.equals(current.getReservationDeadline(), request.getReservationDeadline())) {
            notificationService.createDeadlineIfStageToday(userId, figureId, request.getName(), current.getStatus(),
                    request.getReservationDeadline());
        }

        return getListItem(userId, figureId);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long figureId) {
        if (figureMapper.delete(userId, figureId) == 0) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        thumbnailImageService.deleteByTargets(userId, ThumbnailTarget.FIGURE, Collections.singletonList(figureId));
    }

    @Override
    @Transactional
    public void deleteAll(Long userId, List<Long> figureIds) {
        List<Long> distinctIds = distinct(figureIds);

        if (distinctIds.isEmpty()) {
            throw new BusinessException(GlobalExceptionCode.BAD_REQUEST, "삭제할 상품 id가 필요합니다");
        }
        if (figureMapper.deleteByIds(userId, distinctIds) != distinctIds.size()) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }

        thumbnailImageService.deleteByTargets(userId, ThumbnailTarget.FIGURE, distinctIds);
    }

    /* 설명 HTML에 쓰인 에디터 이미지를 이 상품에 연결한다. 업로드 경로가 정확히 같은 이미지만 연결하고 외부 주소는 무시한다 */
    private void linkEditorImages(Long userId, Long figureId, String description) {
        List<String> filePaths = editorImageService.extractFilePaths(description);

        if (!filePaths.isEmpty()) {
            figureEditorImageMapper.insertAllByFilePaths(userId, figureId, filePaths);
        }
    }

    /* 모든 분류 id가 현재 사용자의 것인지 확인한다. 없거나 남의 것이면 404 */
    private void checkCategories(Long userId, Long productTypeId, Long shopId, Long makerId,
                                 List<Long> seriesIds, List<Long> characterIds) {
        if (productTypeMapper.selectById(userId, productTypeId) == null
                || shopMapper.selectById(userId, shopId) == null
                || makerMapper.selectById(userId, makerId) == null) {
            throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
        }
        for (Long seriesId : seriesIds) {
            if (seriesMapper.selectById(userId, seriesId) == null) {
                throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
            }
        }
        for (Long characterId : characterIds) {
            if (characterMapper.selectById(userId, characterId) == null) {
                throw new BusinessException(GlobalExceptionCode.NOT_FOUND);
            }
        }
    }

    private List<Long> distinct(List<Long> figureIds) {
        if (figureIds == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(new LinkedHashSet<>(figureIds));
    }

    /* 배송예정월은 해당 월 1일로 저장한다 */
    private LocalDate firstDayOfMonth(LocalDate date) {
        return date == null ? null : date.withDayOfMonth(1);
    }
}
