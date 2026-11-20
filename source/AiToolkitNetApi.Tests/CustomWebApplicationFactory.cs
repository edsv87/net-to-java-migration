using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using AiToolkitNetApi.Data;
using AiToolkitNetApi.Models;
using Microsoft.AspNetCore.Authentication;
using Microsoft.AspNetCore.Authorization;
using System.Security.Claims;

namespace AiToolkitNetApi.Tests;

/// <summary>
/// Custom WebApplicationFactory for integration testing with in-memory database
/// </summary>
public class CustomWebApplicationFactory : WebApplicationFactory<Program>
{
    protected override void ConfigureWebHost(IWebHostBuilder builder)
    {
        // Configure test settings to use InMemory database
        builder.ConfigureAppConfiguration(config =>
        {
            var testSettings = new Dictionary<string, string?>
            {
                ["Database:ConnectionString"] = "InMemory",
                ["Auth:Secret"] = "test-secret-key-minimum-32-characters-long",
                ["Auth:Issuer"] = "test-issuer",
                ["Auth:Audience"] = "test-audience"
            };
            config.AddInMemoryCollection(testSettings);
        });

        builder.ConfigureServices(services =>
        {
            // Remove existing authentication and authorization services for testing
            var authService = services.FirstOrDefault(d => 
                d.ServiceType.ToString().Contains("Authentication"));
            if (authService != null)
            {
                services.Remove(authService);
            }

            // Add test authentication that always succeeds
            services.AddAuthentication("TestScheme")
                .AddScheme<AuthenticationSchemeOptions, TestAuthHandler>("TestScheme", options => { });
            
            services.AddAuthorization(options =>
            {
                options.DefaultPolicy = new AuthorizationPolicyBuilder("TestScheme")
                    .RequireAuthenticatedUser()
                    .Build();
            });

            // Remove the existing DbContext registrations to prevent dual provider registration
            var dbContextOptions = services.FirstOrDefault(x =>
                x.ServiceType == typeof(DbContextOptions<ApplicationDbContext>));
            if (dbContextOptions != null)
            {
                services.Remove(dbContextOptions);
            }

            // Add DbContext using in-memory database for testing
            // Use a unique database name to ensure test isolation
            var dbName = $"InMemoryTestDb_{Guid.NewGuid()}";
            services.AddDbContext<ApplicationDbContext>(options =>
            {
                options.UseInMemoryDatabase(dbName);
            });

            // Build the service provider
            var serviceProvider = services.BuildServiceProvider();

            // Create a scope to obtain a reference to the database context
            using var scope = serviceProvider.CreateScope();
            var scopedServices = scope.ServiceProvider;
            var db = scopedServices.GetRequiredService<ApplicationDbContext>();

            // Ensure the database is created
            db.Database.EnsureCreated();

            // Seed test data if needed
            SeedTestData(db);
        });

        builder.UseEnvironment("Testing");
    }

    private static void SeedTestData(ApplicationDbContext context)
    {
        // Clear existing data
        context.SampleEntities.RemoveRange(context.SampleEntities);
        context.SaveChanges();

        // Add test data
        context.SampleEntities.AddRange(
            new SampleEntity
            {
                Id = 1,
                Name = "Test Entity 1",
                Description = "Test Description 1",
                CreatedAt = DateTime.UtcNow
            },
            new SampleEntity
            {
                Id = 2,
                Name = "Test Entity 2",
                Description = "Test Description 2",
                CreatedAt = DateTime.UtcNow
            }
        );

        context.SaveChanges();
    }
}

/// <summary>
/// Test authentication handler that always authenticates successfully
/// </summary>
public class TestAuthHandler : AuthenticationHandler<AuthenticationSchemeOptions>
{
    public TestAuthHandler(
        Microsoft.Extensions.Options.IOptionsMonitor<AuthenticationSchemeOptions> options,
        Microsoft.Extensions.Logging.ILoggerFactory logger,
        System.Text.Encodings.Web.UrlEncoder encoder)
        : base(options, logger, encoder)
    {
    }

    protected override Task<AuthenticateResult> HandleAuthenticateAsync()
    {
        var claims = new[]
        {
            new Claim(ClaimTypes.Name, "TestUser"),
            new Claim(ClaimTypes.NameIdentifier, "test-user-id")
        };
        var identity = new ClaimsIdentity(claims, "TestScheme");
        var principal = new ClaimsPrincipal(identity);
        var ticket = new AuthenticationTicket(principal, "TestScheme");

        return Task.FromResult(AuthenticateResult.Success(ticket));
    }
}
