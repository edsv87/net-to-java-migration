using System.ComponentModel.DataAnnotations;

namespace AiToolkitNetApi.Models.DTOs;

/// <summary>
/// DTO for creating a new package
/// </summary>
public class CreatePackageDto
{
    /// <summary>
    /// Optional custom tracking number (if not provided, system generates one)
    /// </summary>
    [RegularExpression(@"^PKG-\d{5}$", ErrorMessage = "Tracking number must follow format: PKG-XXXXX")]
    public string? TrackingNumber { get; set; }

    /// <summary>
    /// Optional shipment reference
    /// </summary>
    [MaxLength(100)]
    public string? ShipmentReference { get; set; }

    /// <summary>
    /// Origin warehouse name (required)
    /// </summary>
    [Required(ErrorMessage = "Origin warehouse is required")]
    [MaxLength(200)]
    public string OriginWarehouse { get; set; } = string.Empty;

    /// <summary>
    /// Final destination location (required)
    /// </summary>
    [Required(ErrorMessage = "Final destination is required")]
    [MaxLength(200)]
    public string FinalDestination { get; set; } = string.Empty;
}

/// <summary>
/// DTO for package response
/// </summary>
public class PackageResponseDto
{
    public int Id { get; set; }
    public string TrackingNumber { get; set; } = string.Empty;
    public string? ShipmentReference { get; set; }
    public string OriginWarehouse { get; set; } = string.Empty;
    public string FinalDestination { get; set; } = string.Empty;
    public string CurrentStatus { get; set; } = string.Empty;
    public DateTime CreatedAt { get; set; }
}

/// <summary>
/// DTO for error response
/// </summary>
public class ErrorResponseDto
{
    public string Error { get; set; } = string.Empty;
    public string? Details { get; set; }
}
