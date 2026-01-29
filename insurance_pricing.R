# Insurance Policy Pricing Calculator
# This script calculates insurance premiums based on various risk factors

# =============================================================================
# BASE RATES AND CONFIGURATION
# =============================================================================

# Base annual premium rates by insurance type
BASE_RATES <- list(
  auto = 800,
  home = 1200,
  health = 3000,
  life = 500
)

# Age multipliers for premium calculation
AGE_MULTIPLIERS <- list(
  auto = function(age) {
    if (age < 25) return(1.5)
    if (age >= 25 && age < 65) return(1.0)
    if (age >= 65) return(1.3)
  },
  health = function(age) {
    if (age < 30) return(0.8)
    if (age >= 30 && age < 50) return(1.0)
    if (age >= 50 && age < 65) return(1.5)
    if (age >= 65) return(2.0)
  },
  life = function(age) {
    if (age < 30) return(0.7)
    if (age >= 30 && age < 50) return(1.0)
    if (age >= 50 && age < 65) return(1.8)
    if (age >= 65) return(3.0)
  }
)

# Deductible discount rates
DEDUCTIBLE_DISCOUNTS <- list(
  "250" = 1.0,
  "500" = 0.95,
  "1000" = 0.90,
  "2500" = 0.80,
  "5000" = 0.70
)

# Coverage level multipliers
COVERAGE_MULTIPLIERS <- list(
  basic = 1.0,
  standard = 1.5,
  premium = 2.0,
  comprehensive = 2.5
)

# =============================================================================
# PRICING FUNCTIONS
# =============================================================================

#' Calculate base premium for a given insurance type
#' @param insurance_type Type of insurance (auto, home, health, life)
#' @return Base premium amount
get_base_premium <- function(insurance_type) {
  if (!insurance_type %in% names(BASE_RATES)) {
    stop(paste("Unknown insurance type:", insurance_type))
  }
  return(BASE_RATES[[insurance_type]])
}

#' Apply age-based adjustment to premium
#' @param premium Current premium amount
#' @param age Policyholder age
#' @param insurance_type Type of insurance
#' @return Adjusted premium
apply_age_adjustment <- function(premium, age, insurance_type) {
  if (insurance_type %in% names(AGE_MULTIPLIERS)) {
    multiplier <- AGE_MULTIPLIERS[[insurance_type]](age)
    return(premium * multiplier)
  }
  return(premium)
}

#' Apply deductible discount to premium
#' @param premium Current premium amount
#' @param deductible Deductible amount as string
#' @return Discounted premium
apply_deductible_discount <- function(premium, deductible) {
  deductible_str <- as.character(deductible)
  if (deductible_str %in% names(DEDUCTIBLE_DISCOUNTS)) {
    discount <- DEDUCTIBLE_DISCOUNTS[[deductible_str]]
    return(premium * discount)
  }
  # For custom deductibles, calculate proportional discount
  deductible_num <- as.numeric(deductible)
  discount <- max(0.5, 1 - (deductible_num / 20000))
  return(premium * discount)
}

#' Apply coverage level adjustment
#' @param premium Current premium amount
#' @param coverage_level Coverage level (basic, standard, premium, comprehensive)
#' @return Adjusted premium
apply_coverage_adjustment <- function(premium, coverage_level) {
  if (!coverage_level %in% names(COVERAGE_MULTIPLIERS)) {
    stop(paste("Unknown coverage level:", coverage_level))
  }
  multiplier <- COVERAGE_MULTIPLIERS[[coverage_level]]
  return(premium * multiplier)
}

#' Apply risk factor adjustments
#' @param premium Current premium amount
#' @param risk_factors Named list of risk factors and their values
#' @return Adjusted premium
apply_risk_factors <- function(premium, risk_factors = list()) {
  adjustment <- 1.0

  # Smoking status (health/life insurance)
  if (!is.null(risk_factors$smoker) && risk_factors$smoker) {
    adjustment <- adjustment * 1.5
  }

  # Driving record (auto insurance)
  if (!is.null(risk_factors$accidents)) {
    adjustment <- adjustment * (1 + 0.1 * risk_factors$accidents)
  }

  if (!is.null(risk_factors$violations)) {
    adjustment <- adjustment * (1 + 0.05 * risk_factors$violations)
  }

  # Property location risk (home insurance)
  if (!is.null(risk_factors$flood_zone) && risk_factors$flood_zone) {
    adjustment <- adjustment * 1.3
  }

  if (!is.null(risk_factors$crime_rate)) {
    # crime_rate expected as "low", "medium", "high"
    crime_multipliers <- list(low = 1.0, medium = 1.15, high = 1.35)
    if (risk_factors$crime_rate %in% names(crime_multipliers)) {
      adjustment <- adjustment * crime_multipliers[[risk_factors$crime_rate]]
    }
  }

  # Health conditions (health/life insurance)
  if (!is.null(risk_factors$chronic_conditions)) {
    adjustment <- adjustment * (1 + 0.2 * risk_factors$chronic_conditions)
  }

  # BMI category (health/life insurance)
  if (!is.null(risk_factors$bmi)) {
    bmi <- risk_factors$bmi
    if (bmi < 18.5 || bmi > 30) {
      adjustment <- adjustment * 1.2
    } else if (bmi > 25) {
      adjustment <- adjustment * 1.1
    }
  }

  return(premium * adjustment)
}

#' Apply loyalty discount for existing customers
#' @param premium Current premium amount
#' @param years_as_customer Number of years as customer
#' @return Discounted premium
apply_loyalty_discount <- function(premium, years_as_customer = 0) {
  if (years_as_customer >= 10) {
    return(premium * 0.85)
  } else if (years_as_customer >= 5) {
    return(premium * 0.90)
  } else if (years_as_customer >= 2) {
    return(premium * 0.95)
  }
  return(premium)
}

#' Apply multi-policy bundle discount
#' @param premium Current premium amount
#' @param num_policies Number of policies with the same insurer
#' @return Discounted premium
apply_bundle_discount <- function(premium, num_policies = 1) {
  if (num_policies >= 3) {
    return(premium * 0.85)
  } else if (num_policies == 2) {
    return(premium * 0.90)
  }
  return(premium)
}

# =============================================================================
# MAIN PRICING FUNCTION
# =============================================================================

#' Calculate total insurance premium
#' @param insurance_type Type of insurance (auto, home, health, life)
#' @param age Policyholder age
#' @param coverage_level Coverage level (basic, standard, premium, comprehensive)
#' @param deductible Deductible amount
#' @param risk_factors Named list of risk factors
#' @param years_as_customer Years as existing customer (for loyalty discount)
#' @param num_policies Number of policies for bundle discount
#' @return List containing premium breakdown and total
calculate_premium <- function(
  insurance_type,
  age,
  coverage_level = "standard",
  deductible = 500,
  risk_factors = list(),
  years_as_customer = 0,
  num_policies = 1
) {
  # Calculate step-by-step for transparency
  base <- get_base_premium(insurance_type)
  after_age <- apply_age_adjustment(base, age, insurance_type)
  after_coverage <- apply_coverage_adjustment(after_age, coverage_level)
  after_deductible <- apply_deductible_discount(after_coverage, deductible)
  after_risk <- apply_risk_factors(after_deductible, risk_factors)
  after_loyalty <- apply_loyalty_discount(after_risk, years_as_customer)
  final_premium <- apply_bundle_discount(after_loyalty, num_policies)

  # Return detailed breakdown
  result <- list(
    insurance_type = insurance_type,
    breakdown = list(
      base_premium = base,
      after_age_adjustment = after_age,
      after_coverage_adjustment = after_coverage,
      after_deductible_discount = after_deductible,
      after_risk_factors = after_risk,
      after_loyalty_discount = after_loyalty,
      final_premium = final_premium
    ),
    annual_premium = round(final_premium, 2),
    monthly_premium = round(final_premium / 12, 2)
  )

  return(result)
}

#' Print premium quote in readable format
#' @param quote Result from calculate_premium function
print_quote <- function(quote) {
  cat("\n")
  cat("=================================================\n")
  cat("        INSURANCE PREMIUM QUOTE                  \n")
  cat("=================================================\n")
  cat(sprintf("Insurance Type: %s\n", toupper(quote$insurance_type)))
  cat("-------------------------------------------------\n")
  cat("Premium Breakdown:\n")
  cat(sprintf("  Base Premium:              $%,.2f\n", quote$breakdown$base_premium))
  cat(sprintf("  After Age Adjustment:      $%,.2f\n", quote$breakdown$after_age_adjustment))
  cat(sprintf("  After Coverage Adjustment: $%,.2f\n", quote$breakdown$after_coverage_adjustment))
  cat(sprintf("  After Deductible Discount: $%,.2f\n", quote$breakdown$after_deductible_discount))
  cat(sprintf("  After Risk Factors:        $%,.2f\n", quote$breakdown$after_risk_factors))
  cat(sprintf("  After Loyalty Discount:    $%,.2f\n", quote$breakdown$after_loyalty_discount))
  cat("-------------------------------------------------\n")
  cat(sprintf("  ANNUAL PREMIUM:            $%,.2f\n", quote$annual_premium))
  cat(sprintf("  MONTHLY PREMIUM:           $%,.2f\n", quote$monthly_premium))
  cat("=================================================\n\n")
}

# =============================================================================
# EXAMPLE USAGE
# =============================================================================

# Example 1: Auto insurance for a young driver
cat("Example 1: Auto Insurance - Young Driver\n")
auto_quote <- calculate_premium(
  insurance_type = "auto",
  age = 22,
  coverage_level = "standard",
  deductible = 500,
  risk_factors = list(accidents = 1, violations = 2),
  years_as_customer = 0,
  num_policies = 1
)
print_quote(auto_quote)

# Example 2: Health insurance for middle-aged person
cat("Example 2: Health Insurance - Middle-aged Non-smoker\n")
health_quote <- calculate_premium(
  insurance_type = "health",
  age = 45,
  coverage_level = "premium",
  deductible = 1000,
  risk_factors = list(smoker = FALSE, bmi = 24, chronic_conditions = 0),
  years_as_customer = 5,
  num_policies = 2
)
print_quote(health_quote)

# Example 3: Home insurance in flood zone
cat("Example 3: Home Insurance - Flood Zone Property\n")
home_quote <- calculate_premium(
  insurance_type = "home",
  age = 55,
  coverage_level = "comprehensive",
  deductible = 2500,
  risk_factors = list(flood_zone = TRUE, crime_rate = "low"),
  years_as_customer = 10,
  num_policies = 3
)
print_quote(home_quote)

# Example 4: Life insurance for senior smoker
cat("Example 4: Life Insurance - Senior Smoker\n")
life_quote <- calculate_premium(
  insurance_type = "life",
  age = 60,
  coverage_level = "standard",
  deductible = 250,
  risk_factors = list(smoker = TRUE, chronic_conditions = 1),
  years_as_customer = 3,
  num_policies = 1
)
print_quote(life_quote)

# =============================================================================
# BATCH PRICING FOR MULTIPLE CUSTOMERS
# =============================================================================

#' Calculate premiums for multiple customers
#' @param customers Data frame with customer information
#' @return Data frame with calculated premiums
batch_calculate_premiums <- function(customers) {
  results <- lapply(1:nrow(customers), function(i) {
    customer <- customers[i, ]

    risk_factors <- list()
    if ("smoker" %in% names(customer)) risk_factors$smoker <- customer$smoker
    if ("accidents" %in% names(customer)) risk_factors$accidents <- customer$accidents
    if ("bmi" %in% names(customer)) risk_factors$bmi <- customer$bmi

    quote <- calculate_premium(
      insurance_type = customer$insurance_type,
      age = customer$age,
      coverage_level = customer$coverage_level,
      deductible = customer$deductible,
      risk_factors = risk_factors,
      years_as_customer = customer$years_as_customer,
      num_policies = customer$num_policies
    )

    return(data.frame(
      customer_id = customer$customer_id,
      annual_premium = quote$annual_premium,
      monthly_premium = quote$monthly_premium
    ))
  })

  return(do.call(rbind, results))
}

# Example batch calculation
cat("\nBatch Pricing Example:\n")
cat("-------------------------------------------------\n")

sample_customers <- data.frame(
  customer_id = c("C001", "C002", "C003"),
  insurance_type = c("auto", "health", "home"),
  age = c(30, 45, 60),
  coverage_level = c("standard", "premium", "basic"),
  deductible = c(500, 1000, 2500),
  smoker = c(FALSE, FALSE, TRUE),
  accidents = c(0, NA, NA),
  bmi = c(NA, 28, NA),
  years_as_customer = c(2, 5, 10),
  num_policies = c(1, 2, 1)
)

batch_results <- batch_calculate_premiums(sample_customers)
print(batch_results)
