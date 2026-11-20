using Microsoft.AspNetCore.Mvc;

namespace AiToolkitNetApi.Controllers;

/// <summary>
/// Basic status controller to test API connectivity
/// </summary>
[ApiController]
[Route("api/[controller]")]
public class StatusController : ControllerBase
{
    private readonly ILogger<StatusController> _logger;

    public StatusController(ILogger<StatusController> logger)
    {
        _logger = logger;
    }

    /// <summary>
    /// Get API status
    /// </summary>
    [HttpGet]
    public ActionResult<object> Get()
    {
        return Ok(new
        {
            Status = "Running",
            Timestamp = DateTime.UtcNow,
            Version = "1.0.0"
        });
    }

    /// <summary>
    /// Simple ping endpoint
    /// </summary>
    [HttpGet("ping")]
    public ActionResult<object> Ping()
    {
        return Ok(new { Message = "pong" });
    }
}
