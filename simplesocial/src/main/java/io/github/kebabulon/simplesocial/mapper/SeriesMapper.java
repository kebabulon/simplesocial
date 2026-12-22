package io.github.kebabulon.simplesocial.mapper;
import io.github.kebabulon.simplesocial.dto.SeriesResponse;
import io.github.kebabulon.simplesocial.entity.Series;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface SeriesMapper {

    @Mapping(source = "author.username", target = "author")
    SeriesResponse toResponse(Series series);
}
