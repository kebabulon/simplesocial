package io.github.kebabulon.simplesocial.service;

import io.github.kebabulon.simplesocial.entity.Tag;
import io.github.kebabulon.simplesocial.repository.TagRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
public class TagService {

    private final TagRepository tagRepository;
    private final TransactionTemplate createTagsTransaction;

    public TagService(TagRepository tagRepository, PlatformTransactionManager transactionManager) {
        this.tagRepository = tagRepository;
        this.createTagsTransaction = new TransactionTemplate(transactionManager);
        this.createTagsTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public List<Tag> getOrCreateTags(Set<String> names) {
        List<Tag> tags = new ArrayList<>(tagRepository.findAllByNameIn(names));
        Set<String> missingNames = new TreeSet<>(names);
        removeFoundNames(missingNames, tags);

        while (!missingNames.isEmpty()) {
            try {
                List<Tag> created = createTagsTransaction.execute(status ->
                        tagRepository.saveAll(missingNames.stream().map(Tag::new).toList()));
                tags.addAll(created);
                break;
            } catch (DataIntegrityViolationException exception) {
                List<Tag> concurrentTags = tagRepository.findAllByNameIn(missingNames);
                if (concurrentTags.isEmpty()) {
                    throw exception;
                }
                tags.addAll(concurrentTags);
                removeFoundNames(missingNames, concurrentTags);
            }
        }

        return tags;
    }

    private void removeFoundNames(Set<String> missingNames, List<Tag> foundTags) {
        for (Tag tag : foundTags) {
            missingNames.remove(tag.getName());
        }
    }
}
