using AiToolkitNetApi.Models;
using Microsoft.EntityFrameworkCore;

namespace AiToolkitNetApi.Data;

/// <summary>
/// Application database context
/// </summary>
public class ApplicationDbContext : DbContext
{
    public ApplicationDbContext(DbContextOptions<ApplicationDbContext> options)
        : base(options)
    {
    }

    public DbSet<SampleEntity> SampleEntities => Set<SampleEntity>();
    public DbSet<Package> Packages => Set<Package>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);

        modelBuilder.Entity<SampleEntity>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.Name).IsRequired().HasMaxLength(200);
            entity.Property(e => e.Description).HasMaxLength(1000);
            entity.HasIndex(e => e.Name);
        });

        modelBuilder.Entity<Package>(entity =>
        {
            entity.HasKey(e => e.Id);
            entity.Property(e => e.TrackingNumber).IsRequired().HasMaxLength(50);
            entity.HasIndex(e => e.TrackingNumber).IsUnique();
            entity.Property(e => e.ShipmentReference).HasMaxLength(100);
            entity.Property(e => e.OriginWarehouse).IsRequired().HasMaxLength(200);
            entity.Property(e => e.FinalDestination).IsRequired().HasMaxLength(200);
            entity.Property(e => e.CurrentStatus).IsRequired().HasMaxLength(50);
            entity.Property(e => e.CreatedBy).HasMaxLength(200);
        });
    }
}
