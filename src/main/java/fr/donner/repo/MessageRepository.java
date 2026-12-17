package fr.donner.repo;

import fr.donner.domain.Message;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MessageRepository extends JpaRepository<Message, Long> {

    /** Every message sent or received by the person, newest first. */
    List<Message> findBySenderIdOrRecipientIdOrderBySentAtDescIdDesc(Long senderId, Long recipientId);

    /** The messages exchanged between two people, oldest first. */
    @Query("""
            select m from Message m
            where (m.sender.id = :personId and m.recipient.id = :otherId)
               or (m.sender.id = :otherId and m.recipient.id = :personId)
            order by m.sentAt, m.id
            """)
    List<Message> findConversation(@Param("personId") Long personId, @Param("otherId") Long otherId);
}
