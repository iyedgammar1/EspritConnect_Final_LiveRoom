package tn.esprit.espritconnect.opportunities.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.espritconnect.auth.repository.UserRepository;
import tn.esprit.espritconnect.opportunities.entity.ApplicationNote;
import tn.esprit.espritconnect.opportunities.repository.ApplicationNoteRepository;
import tn.esprit.espritconnect.opportunities.repository.ApplicationRepository;

import java.util.List;
import java.util.Map;

/** R-M3 : notes & tags sur candidatures (privees au recruteur). */
@Service @RequiredArgsConstructor @Transactional
public class ApplicationNoteService {

    private final ApplicationNoteRepository noteRepo;
    private final ApplicationRepository appRepo;
    private final UserRepository userRepo;

    public ApplicationNote add(Long applicationId, Long authorId, String content, String tag) {
        var app = appRepo.findById(applicationId).orElseThrow(() -> new IllegalArgumentException("Application introuvable"));
        if (!app.getOpportunity().getPostedBy().getId().equals(authorId)) {
            throw new IllegalStateException("Tu ne peux noter que les candidatures sur tes offres");
        }
        var author = userRepo.findById(authorId).orElseThrow();
        return noteRepo.save(ApplicationNote.builder()
            .application(app)
            .author(author)
            .content(content)
            .tag(tag)
            .build());
    }

    public void remove(Long noteId, Long userId) {
        var n = noteRepo.findById(noteId).orElseThrow();
        if (!n.getAuthor().getId().equals(userId)) throw new IllegalStateException("Non autorise");
        noteRepo.delete(n);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(Long applicationId, Long authorId) {
        return noteRepo.findByApplicationIdAndAuthorIdOrderByCreatedAtDesc(applicationId, authorId).stream()
            .map(n -> Map.<String, Object>of(
                "id", n.getId(),
                "content", n.getContent(),
                "tag", n.getTag() == null ? "" : n.getTag(),
                "createdAt", n.getCreatedAt()
            )).toList();
    }
}
