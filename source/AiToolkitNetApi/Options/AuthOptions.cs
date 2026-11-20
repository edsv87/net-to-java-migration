namespace AiToolkitNetApi.Options;

/// <summary>
/// OAuth 2.0 authentication configuration options
/// </summary>
public class AuthOptions
{
    public const string SectionName = "Auth";
    
    public string Authority { get; set; } = string.Empty;
    public string Audience { get; set; } = string.Empty;
    public string Issuer { get; set; } = string.Empty;
    public string Secret { get; set; } = string.Empty;
    public bool RequireHttpsMetadata { get; set; } = true;
}
