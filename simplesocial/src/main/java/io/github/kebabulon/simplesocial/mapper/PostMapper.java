package io.github.kebabulon.simplesocial.mapper;
import io.github.kebabulon.simplesocial.dto.PostResponse;

import io.github.kebabulon.simplesocial.entity.Post;
import io.github.kebabulon.simplesocial.entity.Tag;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.List;
import java.util.Set;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface PostMapper {

    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "user.username", target = "username")
    PostResponse toResponse(Post post);

    default List<String> mapTags(Set<Tag> tags) {
        return tags.stream().map(Tag::getName).sorted().toList();
    }
}
