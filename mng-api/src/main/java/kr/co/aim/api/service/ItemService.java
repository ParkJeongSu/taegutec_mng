package kr.co.aim.api.service;

import kr.co.aim.api.dto.ItemResponse;
import kr.co.aim.domain.model.MaterialDef;
import kr.co.aim.domain.model.ProductDef;
import kr.co.aim.domain.repository.MaterialDefRepository;
import kr.co.aim.domain.repository.ProductDefRepository;
import kr.co.aim.domain.repository.condition.ItemSearchCondition;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ItemService {

    private final ProductDefRepository productDefRepository;
    private final MaterialDefRepository materialDefRepository;

    @Transactional(value = "mssqlTransactionManager", readOnly = true)
    public Page<ItemResponse> findAllItems(ItemSearchCondition condition, Pageable pageable) {
        String itemType = (condition != null && condition.getItemType() != null)
                ? condition.getItemType().trim() : "";
        String itemNameFilter = (condition != null && condition.getItemName() != null)
                ? condition.getItemName().trim().toLowerCase() : "";

        List<ItemResponse> mergedList = new ArrayList<>();

        if (itemType.isEmpty() || "PRODUCT".equalsIgnoreCase(itemType)) {
            List<ProductDef> productDefs = productDefRepository.findAll();
            for (ProductDef productDef : productDefs) {
                ItemResponse item = ItemResponse.fromProductDef(productDef);
                if (item != null) {
                    mergedList.add(item);
                }
            }
        }

        if (itemType.isEmpty() || "MATERIAL".equalsIgnoreCase(itemType)) {
            List<MaterialDef> materialDefs = materialDefRepository.findAll();
            for (MaterialDef materialDef : materialDefs) {
                ItemResponse item = ItemResponse.fromMaterialDef(materialDef);
                if (item != null) {
                    mergedList.add(item);
                }
            }
        }

        List<ItemResponse> filteredList;
        if (itemNameFilter.isEmpty()) {
            filteredList = mergedList;
        } else {
            filteredList = new ArrayList<>();
            for (ItemResponse item : mergedList) {
                if (item.getItemName() != null && item.getItemName().toLowerCase().contains(itemNameFilter)) {
                    filteredList.add(item);
                }
            }
        }

        if (pageable == null || pageable.isUnpaged()) {
            return new PageImpl<>(filteredList, pageable != null ? pageable : Pageable.unpaged(), filteredList.size());
        }

        int total = filteredList.size();
        int start = (int) pageable.getOffset();
        if (start >= total) {
            return new PageImpl<>(Collections.emptyList(), pageable, total);
        }
        int end = Math.min(start + pageable.getPageSize(), total);
        return new PageImpl<>(filteredList.subList(start, end), pageable, total);
    }
}
