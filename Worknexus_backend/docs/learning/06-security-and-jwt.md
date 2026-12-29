# 6. Spring Security & JWT

This is the trickiest part of the project. Take it slowly.

## The goal

Two related but different things:
- **Authentication** ("authn") — *who are you?* (proven by username + password, then a token).
- **Authorization** ("authz") — *what are you allowed to do?* (driven by your role).

We want a **stateless** API: the server keeps **no session** in memory. Instead, after login the client gets a **token** and sends it on every request. The server can verify the token without remembering anything.

## What is a JWT?

A **JSON Web Token** is a signed string with three dot-separated parts:
```
header.payload.signature
eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbiIsImV4cCI6...}.4f3c...
```
- **header** — algorithm info (e.g. HS256).
- **payload (claims)** — data like `sub` (subject = username) and `exp` (expiry).
- **signature** — an HMAC of header+payload using a **secret key** only the server knows.

Because it's signed, the server can detect any tampering. The payload is only **base64-encoded, not encrypted** — never put secrets (like passwords) in it.

## Storing passwords: BCrypt

We never store raw passwords. `SecurityConfig` defines:
```java
@Bean
public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
```
BCrypt is a **one-way hash** with a built-in salt. On registration we store the hash; on login we hash the input and compare. Even if the DB leaks, raw passwords aren't exposed.

## The `User` entity is also a `UserDetails`

File: `entity/User.java` implements Spring Security's `UserDetails` interface:
```java
public class User implements UserDetails {
    private String username;
    private String password;     // BCrypt hash
    private Role role;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.name())); // e.g. "ROLE_ADMIN"
    }
}
```
Spring Security speaks the `UserDetails` language. By making our entity implement it, Spring can use our users directly. A user's **authorities** are derived from its `Role`.

> The `ROLE_` prefix matters. Spring's `hasRole("ADMIN")` automatically looks for an authority named `ROLE_ADMIN`. That's why the enum values are `ROLE_ADMIN`, etc.

## Loading users: UserDetailsService

File: `security/UserDetailsServiceImpl.java`
```java
public UserDetails loadUserByUsername(String username) {
    return userRepository.findByUsername(username)
        .orElseThrow(() -> new UsernameNotFoundException(...));
}
```
Spring calls this during login to fetch the user from the DB.

## The login flow (AuthController)

File: `controller/AuthController.java`
```java
@PostMapping("/login")
public ResponseEntity<JwtResponseDto> login(@Valid @RequestBody LoginRequestDto req) {
    Authentication auth = authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword()));
    UserDetails user = (UserDetails) auth.getPrincipal();
    String token = jwtUtils.generateToken(user);
    return ResponseEntity.ok(JwtResponseDto.builder().token(token)...build());
}
```
Steps:
1. `authenticationManager.authenticate(...)` checks username + password (using `UserDetailsService` + `PasswordEncoder`). Throws if wrong.
2. On success, `JwtUtils.generateToken(...)` creates a signed token with the username as subject and an expiry.
3. The client stores the token and sends it as `Authorization: Bearer <token>` on future requests.

## The per-request flow (the filter chain)

Every incoming request passes through a chain of **filters** before reaching a controller. We inserted our own filter.

File: `security/JwtAuthenticationFilter.java` (extends `OncePerRequestFilter` — runs once per request):
```java
String token = parseJwt(request);                 // read "Bearer xxx"
if (token != null && jwtUtils.validateToken(token)) {
    String username = jwtUtils.extractUsername(token);
    UserDetails user = userDetailsService.loadUserByUsername(username);
    var authentication = new UsernamePasswordAuthenticationToken(
        user, null, user.getAuthorities());
    SecurityContextHolder.getContext().setAuthentication(authentication); // "you are now logged in for this request"
}
filterChain.doFilter(request, response);           // continue
```
If the token is valid, it puts an `Authentication` into the **SecurityContext** (a per-request holder). Now downstream code knows who the user is and what roles they have. If invalid, the context stays empty and protected endpoints will reject the request.

## The rules: SecurityConfig

File: `config/SecurityConfig.java`
```java
http
  .csrf(disable)                                   // not needed for stateless token APIs
  .cors(...)                                        // allow the React origin
  .sessionManagement(STATELESS)                     // no server sessions
  .authorizeHttpRequests(auth -> auth
     .requestMatchers("/api/auth/**").permitAll()   // login/register are public
     .requestMatchers("/swagger-ui/**", "/api-docs/**").permitAll()
     .requestMatchers(GET, "/api/employees/**").hasAnyRole("ADMIN","MANAGER","EMPLOYEE")
     .requestMatchers("/api/employees/**").hasAnyRole("ADMIN","MANAGER")  // POST/PUT/DELETE
     .requestMatchers(GET, "/api/departments/**").hasAnyRole("ADMIN","MANAGER","EMPLOYEE")
     .requestMatchers("/api/departments/**").hasRole("ADMIN")
     .anyRequest().authenticated())
  .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
```
Read it top-down — the first matching rule wins:
- Auth + Swagger endpoints: open to everyone.
- **Reading** employees: any logged-in role.
- **Writing** employees: only ADMIN or MANAGER.
- Departments: approved users can read. Only admins can write.
- Everything else: must be authenticated.

`.addFilterBefore(...)` plugs our JWT filter into the chain *before* the username/password filter.

### Method-level security
`@EnableMethodSecurity` is on, so you could also guard individual methods with `@PreAuthorize("hasRole('ADMIN')")`. We mostly use URL rules here, but method security is handy for finer control.

## Clean 401s: the entry point

File: `security/JwtAuthEntryPoint.java` — when an unauthenticated user hits a protected URL, Spring calls this to return a tidy JSON 401 instead of a default HTML error page.

## CORS (why the React app can call us)

Browsers block cross-origin requests by default. The React app runs on `localhost:3000`, the API on `localhost:8080` — different origins. The `cors(...)` config in `SecurityConfig` explicitly allows the browser to make these calls. (This replaced the old, insecure `@CrossOrigin("*")` on the controller.)

## End-to-end summary

```
Register → password hashed (BCrypt) → account saved pending admin approval
Login    → credentials checked → signed JWT returned
Request  → JwtAuthenticationFilter validates token and checks the account is enabled → SecurityContext set
          → SecurityConfig rules check the user's role for that URL/method
          → allowed: controller runs;  denied: 401/403 JSON
```
