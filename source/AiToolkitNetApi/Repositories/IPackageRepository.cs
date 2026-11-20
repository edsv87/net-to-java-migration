using AiToolkitNetApi.Models;

namespace AiToolkitNetApi.Repositories;

/// <summary>
/// Repository interface for Package operations
/// </summary>
public interface IPackageRepository
{
    /// <summary>
    /// Get package by tracking number
    /// </summary>
    Task<Package?> GetByTrackingNumberAsync(string trackingNumber);

    /// <summary>
    /// Get package by ID
    /// </summary>
    Task<Package?> GetByIdAsync(int id);

    /// <summary>
    /// Check if tracking number exists
    /// </summary>
    Task<bool> TrackingNumberExistsAsync(string trackingNumber);

    /// <summary>
    /// Create a new package
    /// </summary>
    Task<Package> CreateAsync(Package package);

    /// <summary>
    /// Update existing package
    /// </summary>
    Task<Package> UpdateAsync(Package package);

    /// <summary>
    /// Get all packages (with pagination)
    /// </summary>
    Task<IEnumerable<Package>> GetAllAsync(int skip = 0, int take = 50);
}
