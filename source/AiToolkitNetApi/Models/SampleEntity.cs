namespace AiToolkitNetApi.Models;

/// <summary>
/// Sample entity for demonstration
/// </summary>
public class SampleEntity
{
    public int Id { get; set; }
    public string Name { get; set; } = string.Empty;
    public string? Description { get; set; }
    public DateTime CreatedAt { get; set; } = DateTime.UtcNow;
}
