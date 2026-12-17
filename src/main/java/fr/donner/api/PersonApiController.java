package fr.donner.api;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import fr.donner.domain.Person;
import fr.donner.repo.PersonRepository;
import fr.donner.security.AccountService;
import fr.donner.web.SignupForm;
import jakarta.validation.Valid;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/personnes")
public class PersonApiController {

    private final PersonRepository people;
    private final AccountService accounts;

    public PersonApiController(PersonRepository people, AccountService accounts) {
        this.people = people;
        this.accounts = accounts;
    }

    static EntityModel<Person> toModel(Person person) {
        return EntityModel.of(person,
                linkTo(methodOn(PersonApiController.class).one(person.getId())).withSelfRel(),
                linkTo(methodOn(PersonApiController.class).all()).withRel("personnes"));
    }

    @GetMapping
    public CollectionModel<EntityModel<Person>> all() {
        return CollectionModel.of(people.findAll().stream().map(PersonApiController::toModel).toList(),
                linkTo(methodOn(PersonApiController.class).all()).withSelfRel());
    }

    @GetMapping("/{id}")
    public EntityModel<Person> one(@PathVariable Long id) {
        return toModel(people.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
    }

    @PostMapping
    public ResponseEntity<EntityModel<Person>> register(@Valid @RequestBody SignupForm form) {
        Person person = accounts.register(form)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "E-mail déjà utilisé"));
        EntityModel<Person> model = toModel(person);
        return ResponseEntity.created(model.getRequiredLink("self").toUri()).body(model);
    }
}
