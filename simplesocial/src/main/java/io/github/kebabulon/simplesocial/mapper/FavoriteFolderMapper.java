package io.github.kebabulon.simplesocial.mapper;

import io.github.kebabulon.simplesocial.dto.FavoriteFolderResponse;
import io.github.kebabulon.simplesocial.entity.FavoriteFolder;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface FavoriteFolderMapper {
    FavoriteFolderResponse toResponse(FavoriteFolder folder);
}
