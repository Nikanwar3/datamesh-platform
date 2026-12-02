package com.datamesh.catalog.mapper;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.catalog.domain.DatasetOwner;
import com.datamesh.catalog.domain.DatasetTag;
import com.datamesh.catalog.dto.DatasetResponse;
import com.datamesh.catalog.dto.OwnerResponse;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface DatasetMapper {

    DatasetResponse toResponse(Dataset dataset);

    OwnerResponse toOwnerResponse(DatasetOwner owner);

    default List<String> mapTags(List<DatasetTag> tags) {
        return tags.stream().map(DatasetTag::getTag).toList();
    }
}
