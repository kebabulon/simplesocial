package io.github.kebabulon.simplesocial.service;

import io.github.kebabulon.simplesocial.dto.CommentRequest;
import io.github.kebabulon.simplesocial.dto.CommentResponse;
import io.github.kebabulon.simplesocial.entity.Comment;
import io.github.kebabulon.simplesocial.entity.Post;
import io.github.kebabulon.simplesocial.entity.User;
import io.github.kebabulon.simplesocial.mapper.CommentMapper;
import io.github.kebabulon.simplesocial.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class CommentService {
    private final UserService userService;
    private final PostService postService;
    private final CommentRepository commentRepository;
    private final CommentMapper commentMapper;

    @Transactional
    public CommentResponse createComment(long postId, long userId, CommentRequest request) {
        Post post = postService.getVisiblePostForUpdate(postId, userId);
        User user = userService.getUser(userId);
        Comment comment = Comment.create(post, user, request.content());
        Comment savedComment = commentRepository.save(comment);
        return commentMapper.toResponse(savedComment);
    }

    @Transactional(readOnly = true)
    public Page<CommentResponse> getComments(long postId, long userId, Pageable pageable) {
        postService.getPost(postId, userId);
        Page<Comment> comments = commentRepository.findAllByPost_IdOrderByCreatedAtDescIdDesc(postId, pageable);

        return comments.map(commentMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Comment getComment(long commentId) {
        return commentRepository.findById(commentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Comment not found"
                ));
    }

    @Transactional
    public void deleteComment(long postId, long commentId, long userId) {
        Comment comment = getComment(commentId);
        if (comment.getPost().getId() != postId) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Comment not found in this post"
            );
        }
        boolean isAuthor = comment.getUser().getId() == userId;
        if (!isAuthor && !userService.getUser(userId).isPoweruser()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed");
        }
        commentRepository.delete(comment);
    }
}
