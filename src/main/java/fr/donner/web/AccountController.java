package fr.donner.web;

import fr.donner.security.AccountService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AccountController {

    private final AccountService accounts;

    public AccountController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping({"/inscription", "/inscription/"})
    public String signupForm(Model model) {
        model.addAttribute("compte", new SignupForm());
        return "inscription";
    }

    @PostMapping({"/inscription", "/inscription/"})
    public String signup(@Valid @ModelAttribute("compte") SignupForm form, BindingResult errors) {
        if (!errors.hasErrors() && accounts.register(form).isEmpty()) {
            errors.rejectValue("email", "duplicate", "Cet e-mail est déjà utilisé.");
        }
        return errors.hasErrors() ? "inscription" : "redirect:/login?inscrit";
    }
}
