package io.github.kebabulon.simplesocial.service;

import io.github.kebabulon.simplesocial.dto.FavoriteFolderRequest;
import io.github.kebabulon.simplesocial.dto.FavoriteFolderResponse;
import io.github.kebabulon.simplesocial.dto.PostResponse;
import io.github.kebabulon.simplesocial.entity.FavoriteFolder;
import io.github.kebabulon.simplesocial.entity.Post;
import io.github.kebabulon.simplesocial.mapper.FavoriteFolderMapper;
import io.github.kebabulon.simplesocial.repository.FavoriteFolderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FavoriteFolderService {

    private final FavoriteFolderRepository folderRepository;
    private final FavoriteFolderMapper folderMapper;
    private final PostService postService;
    private final UserService userService;

    @Transactional(readOnly = true)
    public List<FavoriteFolderResponse> getFolders(long userId) {
        return folderRepository.findAllByUser_IdOrderByNameAsc(userId).stream()
                .map(folderMapper::toResponse)
                .toList();
    }

    @Transactional
    public FavoriteFolderResponse createFolder(FavoriteFolderRequest request, long userId) {
        FavoriteFolder folder = new FavoriteFolder(request.name().strip(), userService.getUser(userId));
        return saveFolder(folder);
    }

    @Transactional
    public FavoriteFolderResponse renameFolder(long folderId, FavoriteFolderRequest request, long userId) {
        FavoriteFolder folder = getOwnedFolder(folderId, userId);
        folder.rename(request.name().strip());
        return saveFolder(folder);
    }

    @Transactional
    public void deleteFolder(long folderId, long userId) {
        folderRepository.delete(getOwnedFolder(folderId, userId));
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getPosts(long folderId, long userId, Pageable pageable) {
        if (!folderRepository.existsByIdAndUser_Id(folderId, userId)) {
            throw folderNotFound();
        }
        return postService.getFolderPosts(folderId, userId, pageable);
    }

    @Transactional
    public void addPost(long folderId, long postId, long userId) {
        if (!folderRepository.existsByIdAndUser_Id(folderId, userId)) {
            throw folderNotFound();
        }
        Post post = postService.saveFavorite(postId, userId);
        getOwnedFolder(folderId, userId).addPost(post);
    }

    @Transactional
    public void removePost(long folderId, long postId, long userId) {
        getOwnedFolder(folderId, userId).removePost(postId);
    }

    void removePostFromAllFolders(long postId) {
        removePostFromFolders(postId, folderRepository.findDistinctByPosts_Id(postId));
    }

    void removePostFromUserFolders(long postId, long userId) {
        removePostFromFolders(postId, folderRepository.findDistinctByUser_IdAndPosts_Id(userId, postId));
    }

    private void removePostFromFolders(long postId, List<FavoriteFolder> folders) {
        for (FavoriteFolder folder : folders) {
            folder.removePost(postId);
        }
    }

    private FavoriteFolderResponse saveFolder(FavoriteFolder folder) {
        try {
            return folderMapper.toResponse(folderRepository.saveAndFlush(folder));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Folder already exists", exception);
        }
    }

    private FavoriteFolder getOwnedFolder(long folderId, long userId) {
        return folderRepository.findByIdAndUser_Id(folderId, userId)
                .orElseThrow(this::folderNotFound);
    }

    private ResponseStatusException folderNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Folder not found");
    }
}
