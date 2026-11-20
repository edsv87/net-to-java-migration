namespace AiToolkitNetApi.Models;

/// <summary>
/// Represents a package in the logistics tracking system
/// </summary>
public class Package
{
    /// <summary>
    /// Internal database identifier
    /// </summary>
    public int Id { get; set; }

    /// <summary>
    /// Unique tracking number (immutable, format: PKG-XXXXX)
    /// </summary>
    public string TrackingNumber { get; set; } = string.Empty;

    /// <summary>
    /// Optional shipment reference
    /// </summary>
    public string? ShipmentReference { get; set; }

    /// <summary>
    /// Origin warehouse/logistics center name
    /// </summary>
    public string OriginWarehouse { get; set; } = string.Empty;

    /// <summary>
    /// Final destination location
    /// </summary>
    public string FinalDestination { get; set; } = string.Empty;

    /// <summary>
    /// Current package status (derived from events)
    /// </summary>
    public string CurrentStatus { get; set; } = "Created";

    /// <summary>
    /// Timestamp when the package was created
    /// </summary>
    public DateTime CreatedAt { get; set; } = DateTime.UtcNow;

    /// <summary>
    /// User or system that created the package
    /// </summary>
    public string CreatedBy { get; set; } = "System";
}
