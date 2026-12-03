package com.gymtracker.backend.service;


import com.gymtracker.backend.dto.user.UserCreate;
import com.gymtracker.backend.dto.user.UserOut;
import com.gymtracker.backend.model.User;
import com.gymtracker.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {
    private final UserRepository repository;
    private final PasswordEncoder encoder;

    public UserService(UserRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    public UserOut register(UserCreate data)
    {
        User existingUser=repository.findByEmail(data.email()).orElse(null);
        if(existingUser !=null){
            if(existingUser.isVerified())
            {
                throw  new ResponseStatusException(HttpStatus.BAD_REQUEST,"Email Already registered");
            }
            repository.delete(existingUser);
            repository.flush();
        }
        String language = data.language() !=null ? data.language(): "it";
        User user = new User(data.email(), data.username(), encoder.encode(data.password()), language);
        return UserOut.from(repository.save(user));
    }

}
