package fr.donner.api;

import fr.donner.domain.ItemLot;
import fr.donner.domain.ItemState;
import fr.donner.domain.Listing;
import fr.donner.domain.Message;
import fr.donner.domain.SavedSearch;
import jakarta.servlet.http.HttpServletResponse;
import java.security.Principal;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * JSON / HAL representations of the URLs of the HTML pages. Spring picks these handlers when the
 * Accept header asks for JSON; browsers (text/html or anything else) still get the HTML pages.
 */
@RestController
public class JsonRepresentationController {

    private final ListingApiController listingApi;
    private final SpaceApiController spaceApi;
    private final LotApiController lotApi;
    private final MessageApiController messageApi;

    public JsonRepresentationController(ListingApiController listingApi, SpaceApiController spaceApi,
                                        LotApiController lotApi, MessageApiController messageApi) {
        this.listingApi = listingApi;
        this.spaceApi = spaceApi;
        this.lotApi = lotApi;
        this.messageApi = messageApi;
    }

    @GetMapping(path = {"/annonces", "/annonces/"},
            produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE})
    public PagedModel<EntityModel<Listing>> listings(@RequestParam(required = false) String q,
                                                     @RequestParam(required = false) String zone,
                                                     @RequestParam(required = false) ItemState etat,
                                                     @RequestParam(required = false) String motCle,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "10") int size,
                                                     @RequestParam(defaultValue = "date") String sort,
                                                     HttpServletResponse response) {
        return listingApi.all(q, zone, etat, motCle, page, size, sort, response);
    }

    @GetMapping(path = {"/annonces/{id:[0-9]+}", "/annonces/{id:[0-9]+}/"},
            produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE})
    public EntityModel<Listing> listing(@PathVariable Long id, HttpServletResponse response) {
        return listingApi.one(id, response);
    }

    @GetMapping(path = {"/personnes/{id:[0-9]+}/favoris", "/personnes/{id:[0-9]+}/favoris/"},
            produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE})
    public CollectionModel<EntityModel<Listing>> favorites(@PathVariable Long id, Principal principal) {
        return spaceApi.favorites(id, principal);
    }

    @GetMapping(path = {"/personnes/{id:[0-9]+}/recherches", "/personnes/{id:[0-9]+}/recherches/"},
            produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE})
    public CollectionModel<EntityModel<SavedSearch>> searches(@PathVariable Long id, Principal principal) {
        return spaceApi.searches(id, principal);
    }

    @GetMapping(path = {"/personnes/{id:[0-9]+}/lots", "/personnes/{id:[0-9]+}/lots/"},
            produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE})
    public CollectionModel<EntityModel<ItemLot>> lots(@PathVariable Long id, Principal principal) {
        return lotApi.lots(id, principal);
    }

    @GetMapping(path = {"/personnes/{id:[0-9]+}/messages", "/personnes/{id:[0-9]+}/messages/"},
            produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE})
    public CollectionModel<EntityModel<Message>> messages(@PathVariable Long id, Principal principal) {
        return messageApi.messages(id, principal);
    }
}
