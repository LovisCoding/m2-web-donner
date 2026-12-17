package fr.donner.security;

import fr.donner.domain.Person;
import fr.donner.repo.PersonRepository;
import fr.donner.web.SignupForm;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private final PersonRepository people;
    private final PasswordEncoder encoder;

    public AccountService(PersonRepository people, PasswordEncoder encoder) {
        this.people = people;
        this.encoder = encoder;
    }

    /** Returns empty if the e-mail is already taken. */
    @Transactional
    public Optional<Person> register(SignupForm form) {
        String email = form.getEmail().trim().toLowerCase();
        if (people.findByEmailIgnoreCase(email).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(people.save(new Person(form.getName().trim(), email, encoder.encode(form.getPassword()))));
    }
}
