using AiToolkitNetApi.Data;
using AiToolkitNetApi.Options;
using AiToolkitNetApi.Repositories;
using AiToolkitNetApi.Services;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.EntityFrameworkCore;
using Microsoft.IdentityModel.Tokens;
using System.Text;

var builder = WebApplication.CreateBuilder(args);

// Configure Options Pattern
builder.Services.Configure<DatabaseOptions>(
    builder.Configuration.GetSection(DatabaseOptions.SectionName));
builder.Services.Configure<AuthOptions>(
    builder.Configuration.GetSection(AuthOptions.SectionName));

// Add Database Context - using factory pattern for deferred configuration
builder.Services.AddDbContext<ApplicationDbContext>((sp, options) =>
{
    var config = sp.GetRequiredService<IConfiguration>();
    var dbOptions = config.GetSection(DatabaseOptions.SectionName).Get<DatabaseOptions>();
    
    if (string.IsNullOrEmpty(dbOptions?.ConnectionString) || dbOptions.ConnectionString.Contains("InMemory"))
    {
        options.UseInMemoryDatabase("DefaultDb");
    }
    else
    {
        options.UseNpgsql(dbOptions.ConnectionString);
    }
});

// Add Authentication
var authOptions = builder.Configuration
    .GetSection(AuthOptions.SectionName)
    .Get<AuthOptions>();

if (authOptions != null)
{
    builder.Services.AddAuthentication(JwtBearerDefaults.AuthenticationScheme)
        .AddJwtBearer(options =>
        {
            options.Authority = authOptions.Authority;
            options.Audience = authOptions.Audience;
            options.RequireHttpsMetadata = authOptions.RequireHttpsMetadata;
            
            if (!string.IsNullOrEmpty(authOptions.Secret))
            {
                options.TokenValidationParameters = new TokenValidationParameters
                {
                    ValidateIssuer = true,
                    ValidateAudience = true,
                    ValidateLifetime = true,
                    ValidateIssuerSigningKey = true,
                    ValidIssuer = authOptions.Issuer,
                    ValidAudience = authOptions.Audience,
                    IssuerSigningKey = new SymmetricSecurityKey(
                        Encoding.UTF8.GetBytes(authOptions.Secret))
                };
            }
        });
}

builder.Services.AddAuthorization();

// Add Repositories
builder.Services.AddScoped<IPackageRepository, PackageRepository>();

// Add Services
builder.Services.AddScoped<IPackageService, PackageService>();

// Add Controllers
builder.Services.AddControllers();

// Add Health Checks
builder.Services.AddHealthChecks()
    .AddDbContextCheck<ApplicationDbContext>();

// Add API Explorer and Swagger (commented out due to compatibility issues with .NET 10)
// builder.Services.AddEndpointsApiExplorer();
// builder.Services.AddSwaggerGen();

var app = builder.Build();

// Configure the HTTP request pipeline
if (app.Environment.IsDevelopment())
{
    // Swagger configuration (commented out due to compatibility issues with .NET 10)
    // app.UseSwagger();
    // app.UseSwaggerUI();
}

app.UseHttpsRedirection();

app.UseAuthentication();
app.UseAuthorization();

app.MapControllers();
app.MapHealthChecks("/health");

app.Run();

// Make the implicit Program class public so test projects can access it
public partial class Program { }
