package br.com.ongs.atividadeongs.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
                          RestAuthenticationEntryPoint authenticationEntryPoint,
                          RestAccessDeniedHandler accessDeniedHandler) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration)
            throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/error").permitAll()

                        // Autenticação e webhooks públicos
                        .requestMatchers(HttpMethod.POST, "/api/auth/registrar", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/webhooks/asaas").permitAll()
                        .requestMatchers("/api/auth/**").authenticated()

                        // Leitura pública (rotas autenticadas específicas vêm antes de /api/animais/*)
                        .requestMatchers("/api/status").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/animais/meus").hasAnyRole("ADM", "PROTETOR")
                        .requestMatchers(HttpMethod.GET, "/api/ong", "/api/ongs", "/api/ongs/*",
                                "/api/animais", "/api/animais/*", "/api/animais/*/foto").permitAll()
                        .requestMatchers("/", "/index.html", "/assets/**", "/css/**", "/js/**",
                                "/data/**", "/favicon.ico", "/uploads/**").permitAll()

                        // Administração global
                        .requestMatchers("/api/usuarios/todos").hasRole("ADM")

                        // Ações de usuário autenticado em animais (itens físicos e apadrinhamentos)
                        .requestMatchers(HttpMethod.POST, "/api/animais/*/itens/doar").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/animais/*/padrinhos").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/animais/*/padrinhos/*").authenticated()

                        // Gestão da ONG / Protetor
                        .requestMatchers(HttpMethod.GET, "/api/ong/minha").hasAnyRole("ADM", "PROTETOR")
                        .requestMatchers(HttpMethod.PUT, "/api/ong").hasAnyRole("ADM", "PROTETOR")
                        .requestMatchers(HttpMethod.GET, "/api/doacoes").hasAnyRole("ADM", "PROTETOR")
                        .requestMatchers("/api/animais/**").hasAnyRole("ADM", "PROTETOR")

                        // Doações do usuário autenticado
                        .requestMatchers("/api/doacoes/**").authenticated()

                        // Dados do próprio usuário
                        .requestMatchers("/api/usuarios/**").authenticated()

                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
