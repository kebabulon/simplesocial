package io.github.kebabulon.simplesocial.service;

import io.github.kebabulon.simplesocial.dto.SeriesDetailsResponse;
import io.github.kebabulon.simplesocial.dto.SeriesPostResponse;
import io.github.kebabulon.simplesocial.dto.SeriesRequest;
import io.github.kebabulon.simplesocial.dto.SeriesResponse;
import io.github.kebabulon.simplesocial.entity.Post;
import io.github.kebabulon.simplesocial.entity.Series;
import io.github.kebabulon.simplesocial.entity.User;
import io.github.kebabulon.simplesocial.mapper.SeriesMapper;
import io.github.kebabulon.simplesocial.repository.PostRepository;
import io.github.kebabulon.simplesocial.repository.SeriesRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class SeriesService {
    private final SeriesRepository seriesRepository;
    private final UserService userService;
    private final SeriesMapper seriesMapper;
    private final PostRepository postRepository;

    @Transactional
    public SeriesResponse createSeries(SeriesRequest request, long authorId){
        User author = userService.getUser(authorId);
        Series series = seriesRepository.save(Series.create(request.title(), author));
        return seriesMapper.toResponse(series);
    }

    @Transactional
    public void addPost(long seriesId, long postId, int position, long currentUserId) {
        if (position < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Position must be at least 1");
        }

        Series series = getOwnedSeries(seriesId, currentUserId);
        Post post = getOwnedPost(postId, currentUserId);

        if (post.getSeries() != null && post.getSeries().getId() != seriesId) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Post belongs to another series");
        }

        if (postRepository.existsBySeries_IdAndSeriesPositionAndIdNot(
                seriesId, position, postId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Position is already taken");
        }
        post.addToSeries(series, position);
    }


    private Series getOwnedSeries(long seriesId, long currentUserId) {
        Series series = seriesRepository.findById(seriesId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Series not found"));

        if (series.getAuthor().getId() != currentUserId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your series");
        }

        return series;
    }

    private Post getOwnedPost(long postId, long currentUserId) {
        Post post = postRepository.findVisiblePost(postId, currentUserId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));

        if (!post.isPublished()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found");
        }

        if (post.getUser().getId() != currentUserId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your post");
        }

        return post;
    }

    @Transactional(readOnly = true)
    public List<SeriesResponse> getAuthorSeries(long authorId) {
        return seriesRepository.findAllByAuthor_IdOrderByCreatedAtDescIdDesc(authorId)
                .stream()
                .map(seriesMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SeriesDetailsResponse getSeriesDetails(long seriesId, long currentUserId) {
        Series series = seriesRepository.findById(seriesId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Series not found"));

        List<SeriesPostResponse> posts = postRepository
                .getSeriesPosts(seriesId, currentUserId)
                .stream()
                .map(post -> new SeriesPostResponse(
                        post.getId(), post.getTitle(), post.getSeriesPosition()))
                .toList();

        return new SeriesDetailsResponse(seriesMapper.toResponse(series), posts);
    }

    @Transactional
    public void removePost(long seriesId, long postId, long currentUserId) {
        getOwnedSeries(seriesId, currentUserId);
        Post post = getOwnedPost(postId, currentUserId);

        if (post.getSeries() == null || post.getSeries().getId() != seriesId) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found in this series");
        }

        post.removeFromSeries();
    }
}
